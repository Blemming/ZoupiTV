"""Certificate verification regressions using stub tools, without real keys."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

SCRIPT = Path(__file__).resolve().with_name('verify-release-apk.sh')
EXPECTED = '2fef93b80521f561d8a544131fea30d40fbfaa16ba455b3f96fb4182cc766f8a'


class VerifyReleaseApkTest(unittest.TestCase):
    def verify(self, output, exit_code=0):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            tool = root / 'build-tools/99.0.0/apksigner'
            tool.parent.mkdir(parents=True)
            tool.write_text('#!/bin/sh\ncat "$FIXTURE"\nexit "$TOOL_EXIT"\n')
            tool.chmod(0o700)
            fixture = root / 'output'
            fixture.write_text(output)
            env = dict(os.environ, ANDROID_HOME=temp, FIXTURE=str(fixture),
                       TOOL_EXIT=str(exit_code), ZOUPITV_CERT_SHA256=EXPECTED)
            return subprocess.run(['bash', str(SCRIPT), 'fixture.apk'], env=env,
                                  capture_output=True, text=True)

    def test_numbered_signer(self):
        self.assertEqual(self.verify(f'Signer #1 certificate SHA-256 digest: {EXPECTED}\n').returncode, 0)

    def test_sdk_range_signer_and_duplicate_certificates(self):
        line = f'Signer (minSdkVersion=28, maxSdkVersion=2147483647) certificate SHA-256 digest: {EXPECTED}\n'
        self.assertEqual(self.verify(line + line).returncode, 0)

    def test_build_tools_37_scheme_labels(self):
        for label in ['V2 Signer:', 'V3 Signer:', 'V3.1 Signer (minSdkVersion=33):']:
            with self.subTest(label=label):
                self.assertEqual(self.verify(f'{label} certificate SHA-256 digest: {EXPECTED}\n').returncode, 0)

    def test_uppercase_digest_and_windows_line_ending(self):
        self.assertEqual(self.verify(f'Signer #1 certificate SHA-256 digest: {EXPECTED.upper()}\r\n').returncode, 0)

    def test_wrong_or_additional_signer_is_rejected(self):
        trusted = f'Signer #1 certificate SHA-256 digest: {EXPECTED}\n'
        wrong = f'Signer #2 certificate SHA-256 digest: {"a" * 64}\n'
        for text in [wrong, trusted + wrong, f'V2 Signer: certificate SHA-256 digest: {"a" * 64}\n']:
            with self.subTest(text=text):
                self.assertNotEqual(self.verify(text).returncode, 0)

    def test_public_key_or_stamp_digest_cannot_substitute_for_signer(self):
        for label in ['Signer #1 public key', 'Source Stamp Signer certificate']:
            with self.subTest(label=label):
                result = self.verify(f'{label} SHA-256 digest: {EXPECTED}\n')
                self.assertNotEqual(result.returncode, 0)

    def test_tool_failure_cannot_pass_with_trusted_output(self):
        result = self.verify(f'Signer #1 certificate SHA-256 digest: {EXPECTED}\n', exit_code=1)
        self.assertNotEqual(result.returncode, 0)


if __name__ == '__main__':
    unittest.main()
