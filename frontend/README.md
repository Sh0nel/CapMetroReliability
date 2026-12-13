# Frontend

Angular 22 dashboard for the Austin Transit Reliability Tracker. See the [root README](../README.md) for the project overview.

Requires Node 24 (`nvm use` picks it up from `.nvmrc`).

| Command          | What it does                                                           |
| ---------------- | ---------------------------------------------------------------------- |
| `npm ci`         | Install the exact dependency versions from `package-lock.json`         |
| `npm start`      | Dev server at http://localhost:4200, reloads on save                   |
| `npm test`       | Unit tests (Vitest), in watch mode; add `-- --watch=false` to run once |
| `npm run lint`   | ESLint on TypeScript and templates                                     |
| `npm run format` | Format all files with Prettier (`format:check` only reports)           |
| `npm run build`  | Production build into `dist/`                                          |
