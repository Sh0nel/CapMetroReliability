# 0002. Formatting and linting enforced in CI

- **Status:** Accepted
- **Date:** 2026-12-13

## Context
Reviewers and interviewers will read this code. Consistent formatting keeps diffs about behavior rather than whitespace, and it's cheapest to adopt before there's much code to reformat.

## Options
- **Enforce formatting and linting in CI from the start** (chosen). Unformatted or lint-failing code fails the build.
- Run tests only, and add formatting later. Less tooling now, but adding it later means one large reformatting commit.

## Decision
- **Java:** the [Spotless](https://github.com/diffplug/spotless) Maven plugin with [Palantir Java Format](https://github.com/palantir/palantir-java-format), plus removal of unused imports. Palantir's style is close to IntelliJ's default (4-space indents, 120 columns). `spotless:check` is bound to `mvnw verify`, so CI enforces it.
- **TypeScript and templates:** [angular-eslint](https://github.com/angular-eslint/angular-eslint) with its recommended and accessibility rules for templates, and Prettier (which the Angular CLI already includes) for formatting. CI runs `format:check` and `lint`.

## Consequences
- Fix formatting with `./mvnw spotless:apply` (backend) or `npm run format` (frontend) before pushing. CI reports a failure but doesn't fix it.
- The formatter and plugin versions are pinned in `backend/pom.xml`, so a formatter release can't change the expected format without a deliberate upgrade.
- IntelliJ's own formatter may disagree with Palantir in small ways. The palantir-java-format IntelliJ plugin makes the IDE format the same way.
