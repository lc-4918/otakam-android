import unittest

from photo_credits import clean_author, has_required_credit


class CreditTest(unittest.TestCase):
    def test_author_loses_its_markup(self):
        self.assertEqual("Jean & Co", clean_author('<a href="//x">Jean &amp;\n Co</a>'))

    def test_assumed_author_keeps_only_the_name(self):
        self.assertEqual("Gemini1980", clean_author(
            "No machine-readable author provided. Gemini1980 assumed (based on copyright claims)."))

    def test_credit_sentences_keep_only_the_name(self):
        self.assertEqual("Balade38", clean_author("The original uploader was Balade38 at French Wikipedia ."))
        self.assertEqual("© Jean", clean_author("This is a work by Jean . Please credit this with : © Jean"))
        self.assertEqual("Gemini1980", clean_author("Gemini1980 23:25, 15 April 2007 (UTC)"))

    def test_unknown_author_is_empty(self):
        self.assertEqual("", clean_author("<b>Unknown author</b><span>Unknown author</span>"))

    def test_only_public_domain_goes_without_author(self):
        self.assertTrue(has_required_credit("", "Public domain"))
        self.assertFalse(has_required_credit("", "CC BY-SA 4.0"))
        self.assertFalse(has_required_credit("Jean", ""))


if __name__ == "__main__":
    unittest.main()
