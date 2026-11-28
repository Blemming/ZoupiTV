"""Check local publishing configuration without touching a device or live feed."""
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]


class PublishConfigTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.env = {key: value for key, value in os.environ.items()
                    if not key.startswith('ZOUPITV_')}
        self.env['GIT_CONFIG_NOSYSTEM'] = '1'
        self.env['GIT_CONFIG_GLOBAL'] = '/dev/null'
        for name in ['tools/publish-lan.sh', 'tools/git-hooks/post-commit']:
            dest = self.root / name
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ROOT / name, dest)
        (self.root / 'app').mkdir()
        (self.root / 'app/build.gradle.kts').write_text('    versionCode = 38\n')
        self.run_command(['git', 'init', '-b', 'main'])
        self.run_command(['git', 'config', 'user.name', 'Fixture'])
        self.run_command(['git', 'config', 'user.email', 'fixture@example.invalid'])
        self.run_command(['git', 'add', '.'])
        self.run_command(['git', 'commit', '-m', 'Fixture'])
        self.bin = self.root / 'bin'
        self.bin.mkdir()
        self.env['PATH'] = str(self.bin) + os.pathsep + self.env['PATH']
        # Every potential network/build command fails locally if reached.
        for name in ['curl', 'ssh']:
            self.stub(name, '#!/bin/sh\nprintf unexpected > touched\nexit 97\n')
        self.stub('../gradlew', '#!/bin/sh\nprintf unexpected > touched\nexit 97\n')

    def run_command(self, command, check=True):
        return subprocess.run(command, cwd=self.root, env=self.env,
                              capture_output=True, text=True, check=check)

    def stub(self, name, body):
        path = self.bin / name
        path.write_text(body)
        path.chmod(0o700)

    def local_config(self):
        (self.root / '.publish.local.env').write_text(
            ': "${ZOUPITV_PUBLISH_HOST:=fixture-host}"\n'
            ': "${ZOUPITV_PUBLISH_DIR:=/fixture/feed}"\n'
            ': "${ZOUPITV_UPDATE_BASE_URL:=https://local.example.invalid/feed}"\n')

    def test_unconfigured_publisher_fails_before_build_or_network(self):
        result = self.run_command(['bash', 'tools/publish-lan.sh'], check=False)
        self.assertNotEqual(result.returncode, 0)
        self.assertIn('ZOUPITV_PUBLISH_HOST', result.stderr)
        self.assertFalse((self.root / 'touched').exists())

    def test_unconfigured_hook_skips_without_network(self):
        result = self.run_command(['bash', 'tools/git-hooks/post-commit'])
        self.assertIn('no LAN update URL configured', result.stderr)
        self.assertFalse((self.root / 'touched').exists())

    def test_local_hook_url_and_environment_override(self):
        self.local_config()
        self.stub('curl', '#!/bin/sh\nprintf "%s\\n" "$@" > curl-args\n'
                         'printf \'{"versionCode":38}\'\n')
        self.run_command(['bash', 'tools/git-hooks/post-commit'])
        self.assertIn('https://local.example.invalid/feed/version.json',
                      (self.root / 'curl-args').read_text())
        self.env['ZOUPITV_UPDATE_BASE_URL'] = 'https://override.example.invalid/feed'
        self.run_command(['bash', 'tools/git-hooks/post-commit'])
        self.assertIn('https://override.example.invalid/feed/version.json',
                      (self.root / 'curl-args').read_text())
        self.assertFalse((self.root / 'touched').exists())

    def test_publisher_build_receives_selected_lan_manifest(self):
        self.local_config()
        self.stub('../gradlew', '#!/bin/sh\nprintf "%s" "$ZOUPITV_UPDATE_MANIFEST_URL" > manifest-url\nexit 96\n')
        self.env['ZOUPITV_UPDATE_BASE_URL'] = 'https://override.example.invalid/feed'
        result = self.run_command(['bash', 'tools/publish-lan.sh'], check=False)
        self.assertEqual(result.returncode, 96)
        self.assertEqual((self.root / 'manifest-url').read_text(),
                         'https://override.example.invalid/feed/version.json')
        self.assertFalse((self.root / 'touched').exists())


if __name__ == '__main__':
    unittest.main()
