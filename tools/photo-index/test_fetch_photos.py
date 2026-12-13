import hashlib
import io
import json
import os
import tempfile
import unittest
from unittest import mock

import fetch_photos
from fetch_photos import COMMONS, ServiceFailure, read_before, request_json


class SteppingClock:
    """Horloge qui avance d'un pas a chaque lecture."""

    def __init__(self, step):
        self.now = 0.0
        self.step = step

    def __call__(self):
        self.now += self.step
        return self.now


class TrickleResponse(io.BytesIO):
    """Reponse qui ne rend qu'un octet par lecture, comme une reponse au compte-gouttes."""

    def read(self, size=-1):
        return super().read(1)


class ReadBeforeTest(unittest.TestCase):
    def test_returns_the_whole_body_in_time(self):
        body = b"x" * (3 * fetch_photos.READ_CHUNK_BYTES + 10)
        self.assertEqual(body, read_before(io.BytesIO(body), deadline=100, clock=SteppingClock(1)))

    def test_gives_up_on_a_trickling_response(self):
        with self.assertRaises(TimeoutError):
            read_before(TrickleResponse(b"x" * 1000), deadline=10, clock=SteppingClock(1))

    def test_timeout_is_retried_like_a_network_error(self):
        self.assertTrue(issubclass(TimeoutError, OSError))


class RequestJsonTest(unittest.TestCase):
    def setUp(self):
        self.cache_dir = tempfile.mkdtemp()
        patcher = mock.patch.object(fetch_photos.time, "sleep")
        patcher.start()
        self.addCleanup(patcher.stop)

    def test_cache_key_is_unchanged(self):
        # Le nom du fichier de cache ne doit jamais changer : il ferait refaire des heures de requetes.
        parameters = dict(action="query", format="json", list="geosearch")
        expected = hashlib.sha1(f"{COMMONS}?action=query&format=json&list=geosearch".encode()).hexdigest()
        with open(os.path.join(self.cache_dir, expected + ".json"), "w", encoding="utf-8") as cached:
            json.dump({"cached": True}, cached)
        with mock.patch.object(fetch_photos.urllib.request, "urlopen") as urlopen:
            self.assertEqual({"cached": True}, request_json(COMMONS, parameters, self.cache_dir))
        urlopen.assert_not_called()

    def test_retries_after_a_too_slow_response(self):
        answers = [TrickleResponse(b'{"slow": true}'), io.BytesIO(b'{"query": {}}')]
        clock = SteppingClock(fetch_photos.REQUEST_TIMEOUT_SECONDS / 4)
        with mock.patch.object(fetch_photos.urllib.request, "urlopen", side_effect=answers) as urlopen, \
                mock.patch.object(fetch_photos.time, "monotonic", clock):
            self.assertEqual({"query": {}}, request_json(COMMONS, {"action": "query"}, self.cache_dir))
        self.assertEqual(2, urlopen.call_count)
        self.assertEqual(fetch_photos.SOCKET_TIMEOUT_SECONDS, urlopen.call_args.kwargs["timeout"])
        self.assertEqual(1, len(os.listdir(self.cache_dir)))

    def test_fails_when_every_attempt_is_too_slow(self):
        clock = SteppingClock(fetch_photos.REQUEST_TIMEOUT_SECONDS)
        with mock.patch.object(fetch_photos.urllib.request, "urlopen",
                               side_effect=lambda *args, **kwargs: TrickleResponse(b"{}")), \
                mock.patch.object(fetch_photos.time, "monotonic", clock):
            with self.assertRaises(ServiceFailure):
                request_json(COMMONS, {"action": "query"}, self.cache_dir, attempts=3)
        self.assertEqual([], os.listdir(self.cache_dir))


if __name__ == "__main__":
    unittest.main()
