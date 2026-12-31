# Live project dashboard

The repository dashboard is a static GitHub Pages site in `dashboard/`. It reads public repository information directly from the GitHub REST API and the feature checklist from the repository's default branch.

## What it displays

- Recent commits on the default branch.
- Open pull requests and issues.
- Visible contributors and branch count.
- Latest GitHub Actions workflow run.
- Latest release, repository language, license and default branch.
- Completion counts calculated from `[x]`, `[~]`, and `[ ]` acceptance criteria in `docs/FEATURE_CHECKLIST.md`.

The checklist percentage counts only verified `[x]` criteria. Partial items are displayed separately and are not counted as complete. This is a progress indicator, not a release-readiness score.

## Deployment

`.github/workflows/deploy-dashboard.yml` deploys the site after changes to the dashboard or feature checklist are pushed to `main`. It can also be started manually with **Actions → Deploy project dashboard → Run workflow**.

One-time repository setup (required before the first deployment):

1. Open [Repository Pages settings](https://github.com/kehlchen/usmp/settings/pages).
2. Under **Build and deployment**, set **Source** to **GitHub Actions**.
3. Save the setting.

The first deployment fails with `Get Pages site failed` / HTTP `404 Not Found` if no Pages site has been created yet. This is a repository setting, not a dashboard build error. The workflow intentionally does not try to create the Pages site automatically: `actions/configure-pages` requires a separate administrator-authorized token (not the default `GITHUB_TOKEN`) for its `enablement: true` option. Enabling Pages once in Settings is the safer setup; after that, the existing workflow can deploy with its normal least-privilege permissions.

After the first successful workflow run, the dashboard is available at:

`https://kehlchen.github.io/usmp/`

If the repository uses a custom Pages domain later, configure it in the same Pages settings.

## Data and limits

The site is static and requires no server, database, token, or secret. Browser requests use GitHub's unauthenticated public API, so API rate limits apply. The page refreshes automatically every 15 minutes and also has a manual refresh button. A workflow deploy on every relevant push to `main` publishes the latest dashboard assets.

The dashboard is public and must contain only public project information. It does not expose secrets, private configuration, or authenticated administration controls.
