from setuptools import setup

with open('/builds/root/remote-administration/ClientMachine/requirements.txt') as f:
    requirements = f.read().splitlines()

with open('/builds/root/remote-administration/ClientMachine/README.md') as f:
    long_description=f.read()

setup(
    name='ClientMachine',
    version="1.0.0",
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
