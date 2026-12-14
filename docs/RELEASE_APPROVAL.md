# Release approval and recovery

The local candidate version is `0.2.0-beta01` for `in.ionxtech:push-android-sdk`. Its proposed tag is `v0.2.0-beta01`. Confirm the version is still unused and both sample and host app acceptance results are approved before creating a release tag. Maven Central coordinates are immutable. Pin consumers to a known working version if a published version is faulty, and release fixes with a new patch version.

## Before enabling the workflow

An organization administrator verifies the `in.ionxtech` Portal namespace and grants the designated maintainer publishing access. If needed, the DNS administrator places the exact Portal verification TXT record at `ionxtech.in`. Distribute the approved signing public key to a Central-supported keyserver and record its fingerprint. [Namespace registration](https://central.sonatype.org/register/namespace/) · [Signing requirements](https://central.sonatype.org/publish/requirements/gpg/)

The owner must configure rules protecting release tags and two GitHub environments, **central-validation** and **central-publication**. Require owner reviewers, restrict both environments to protected release tags, disable self-approval and prevent protection bypass. Configure these in GitHub before allowing privileged workflow runs. A YAML environment name alone cannot enforce a required reviewer. Each environment needs scoped Central token username and password. Only validation needs the armored release key, passphrase and the expected public fingerprint. The exact environment variable and secret names are in the [workflow](../.github/workflows/release.yml). Keep secrets out of repository-level variables, sample build inputs and caches. The workflow does not request a build scan.

## Approve and inspect

1. Review the [distribution decisions](ATTRIBUTION.md) and the actual [phone acceptance results](../sample-app/README.md). The app owner confirms its environment and routes. Make the tag point to the exact accepted commit.
2. The tag runs CI and creates an unsigned candidate. Inspect the reports, source revision, notes, SHA-256 manifest and isolated sample build. Workflow dispatch on that protected tag with **upload** requests approval for a new candidate run. Identical-version releases share a concurrency group.
3. Approve the validation environment only after reviewing this run's candidate. The job rechecks the tag, revision, file digests and manifest, signs the tested files, verifies every signature using a separate public keyring and uploads a `USER_MANAGED` deployment. It records the ID in the run summary and waits for `VALIDATED`. Review Portal errors for a failed deployment. The workflow compares the staged files to the candidate. [Portal API](https://central.sonatype.org/publish/publish-portal-api/)
4. If an upload was interrupted, inspect the Portal deployments by coordinate and commit first. Resume with the recorded deployment ID. If the upload response was lost, find the deployment before starting another upload. A digest mismatch requires a new reviewed candidate. Do not promote an unknown deployment.
5. Public distribution requires a separate approval in **central-publication**. The job queries status before promoting the validated ID and waits for `PUBLISHED`. After Maven Central propagation, an isolated consumer checks the published AAR digest and builds, installs and launches the sample on a clean emulator. Use the dependency and repository migration in the [installation guide](INSTALLATION.md).

Owner approval is required before enabling remote jobs, changing visibility, uploading a validation bundle or publishing it. The local rehearsal only needs the wrapper, Android toolchain and dependency downloads. [Local commands](RELEASE_CHECKS.md)
