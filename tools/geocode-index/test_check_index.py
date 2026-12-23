"""Tests de check_index.py : python3 -m unittest test_check_index (depuis tools/geocode-index)."""
import gzip
import hashlib
import os
import tempfile
import unittest

import check_index


class CheckIndexTest(unittest.TestCase):
    def setUp(self):
        temporary_directory = tempfile.TemporaryDirectory()
        self.addCleanup(temporary_directory.cleanup)
        self.directory = temporary_directory.name
        self.packed = gzip.compress(b"places" * 100)
        self.write("E5_N45.gc.sqlite.gz", self.packed)
        self.write_index(f"E5_N45 {len(self.packed)} 600 1794605339824\n")

    def write(self, name, content):
        with open(os.path.join(self.directory, name), "wb") as written_file:
            written_file.write(content)

    def write_index(self, text):
        self.write("index.txt", text.encode())

    def problems(self):
        return check_index.find_problems(self.directory)

    def test_consistent_directory_has_no_problem(self):
        self.assertEqual([], self.problems())

    def test_truncated_file_is_reported(self):
        self.write("E5_N45.gc.sqlite.gz", self.packed[:-1])
        self.assertIn("octets", self.problems()[0])

    def test_wrong_unpacked_size_is_reported(self):
        self.write_index(f"E5_N45 {len(self.packed)} 601 1794605339824\n")
        self.assertIn("decompressee", self.problems()[0])

    def test_missing_file_is_reported(self):
        self.write_index(f"E5_N45 {len(self.packed)} 600 1\nE0_N45 10 20 1\n")
        self.assertEqual(["E0_N45.gc.sqlite.gz : absent"], self.problems())

    def test_file_missing_from_index_is_reported(self):
        self.write("E0_N45.gc.sqlite.gz", self.packed)
        self.assertEqual(["E0_N45.gc.sqlite.gz : pas dans index.txt"], self.problems())

    def test_empty_or_unreadable_index_is_reported(self):
        self.write_index("E5_N45 10\n")
        self.assertIn("ligne illisible", self.problems()[0])
        self.write_index("")
        self.assertIn("vide", self.problems()[0])

    def test_checksums_cover_every_file_and_the_index(self):
        lines = check_index.checksum_lines(self.directory)
        self.assertEqual(f"{hashlib.sha256(self.packed).hexdigest()}  E5_N45.gc.sqlite.gz", lines[0])
        self.assertTrue(lines[1].endswith("  index.txt"))


if __name__ == "__main__":
    unittest.main()
