from pathlib import Path
from setuptools import setup

base_dir = Path(__file__).resolve().parent
version_ns = {}

exec((base_dir / "src" / "client_version.py").read_text(encoding="utf-8"), version_ns)

with open(base_dir / "requirements.txt", encoding="utf-8") as f:
    requirements = f.read().splitlines()

with open(base_dir / "README.md", encoding="utf-8") as f:
    long_description = f.read()

setup(
    name='ClientMachine',
    version=version_ns["CLIENT_VERSION"],
    packages=['clientmachine'],
    package_dir={'clientmachine': 'src/'},
    description='Client machine app',
    long_description=long_description,
    install_requires=requirements,
    entry_points={
        'console_scripts':['clientmachine=clientmachine.main']
    },
    python_requires=">=3.11"
)
