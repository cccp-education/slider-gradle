# Security Policy

## Supported versions

Security fixes are applied to the latest published `slider-plugin` version on
the `main` branch.

## Reporting a vulnerability

Please **do not** open a public GitHub issue for a vulnerability.

Report it privately to the maintainers (repository security advisories or the
contact address in the plugin metadata) with:

- the affected version;
- a description of the issue and impact;
- minimal reproduction steps (a deck or command is enough);
- any suggested fix.

You will receive an acknowledgement, then a status update after triage. Please
allow a reasonable delay before public disclosure.

## Secrets

Never commit API keys, tokens, passwords or private keys. Configuration files
such as `slides-context.yml`, `site.yml` or provider key files must stay out of
version control when they contain credentials.

If you accidentally commit a secret, rotate it immediately and notify the
maintainers.
