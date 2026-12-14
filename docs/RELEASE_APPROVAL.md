# Release approval and recovery

The [beta release run](https://github.com/ionxtech/ionxpush-android-sdk/actions/runs/49382797448) published `0.2.0-beta01` from [`v0.2.0-beta01`](https://github.com/ionxtech/ionxpush-android-sdk/tree/v0.2.0-beta01). Its final job verified the public AAR and launched the sample. Genuine FCM delivery and host app acceptance are separate [phone checks](../sample-app/README.md#genuine-fcm-delivery).

## GitHub configuration

The [release workflow](../.github/workflows/release.yml) uses protected `v*` tags and two GitHub environments. The tag ruleset restricts updates and deletions. Each environment accepts `v*` tags and requires a reviewer. The current settings allow self-review and administrator bypass, so these gates do not guarantee two independent reviewers.

| Location | Configuration |
| --- | --- |
| Both environments | Environment secrets `CENTRAL_TOKEN_USERNAME` and `CENTRAL_TOKEN_PASSWORD` for an authorized publisher |
| `central-validation` only | Environment secrets `RELEASE_KEY_ASC` and `RELEASE_KEY_PASSWORD`, plus the environment **variable** `RELEASE_KEY_FINGERPRINT` |
| Repository Actions secrets | `SLACK_WEBHOOK_URL` for the deployment channel |

Keep publishing credentials out of repository-wide secrets, build properties, sample configuration, logs and caches. Keep signing backups outside the checkout. Review the workflow and scripts at the selected tag before granting access.

## Approve and inspect

1. [Prepare the version](PUBLISHING.md#prepare-a-new-version). Push the approved tag at the reviewed commit. This runs checks and builds an unsigned candidate. A tag push alone does not upload anything.
2. Inspect the checks, device reports, release notes, source revision and `candidate.json`. From **Actions → SDK release → Run workflow**, select the protected tag, enable **upload** and leave **deployment** empty for a first upload. The dispatch repeats checks and produces its own candidate. Runs for one ref share a concurrency group.
3. **Validation approval.** Review the dispatched run's candidate and AAR digest. Approving `central-validation` authorizes signing and upload. The job verifies the manifest and revision, signs the files, checks signatures in a separate public keyring, uploads in `USER_MANAGED` mode and records the deployment ID. It waits for `VALIDATED` and compares staged files to the approved digests.
4. **Publication approval.** Check that the deployment ID and version match the reviewed candidate. Approving `central-publication` authorizes public distribution. The job checks the deployment state before promotion and waits for `PUBLISHED`.
5. **Installation check.** The final job waits for Central propagation, compares the AAR SHA-256 and builds an isolated consumer with a fresh Gradle home. It installs and launches the sample on API 36. Confirm success before announcing availability. [Installation](INSTALLATION.md)

## Slack alerts

[SDK checks](../.github/workflows/checks.yml) and [SDK release](../.github/workflows/release.yml) call the [Slack helper](../release/slack_alerts.py) inside existing jobs. There is no dedicated notification workflow, polling job or extra approval in Slack. A successful protected upload run sends three messages.

| Message | What to do |
| --- | --- |
| Candidate ready | Inspect the dispatched candidate and review validation approval. |
| Central validated | Verify the deployment and decide whether to publish. |
| Published and verified | Use the dependency shown in the message. |

Failed trusted checks and release jobs can send one alert per failed job with a link and suggested action. A failed install check can occur after publication. Routine successes, pull requests and individual test steps stay quiet. Alert delivery is best effort. GitHub remains the source of truth if the webhook fails. The beta release tag predates these inline alerts.

## Resume or recover

- **Interrupted upload.** Check the run summary and Central Portal by coordinate and revision. For a known validation deployment, rerun the dispatch with **upload** enabled and **deployment** set to its existing ID. The script checks that deployment instead of creating a new one. If the response was lost, locate the deployment before retrying.
- **Validation failed or digests differ.** Stop and inspect the [Portal status](https://central.sonatype.org/publish/publish-portal-api/). Review a corrected candidate before continuing. Never promote an unrecognized deployment.
- **Promotion started or completed.** Check the existing ID and publication state. For a propagation delay, retry verification. Avoid submitting another upload.
- **Faulty published version.** Pin consumers to a known working version and prepare a new version. Preserve the original tag and artifact.
