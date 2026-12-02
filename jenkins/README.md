# Jenkins local setup

This Jenkins setup is intended for local development. The Docker socket gives
Jenkins root-equivalent control of the host Docker daemon. Keep the ports bound
to localhost, do not run untrusted Jenkinsfiles, and do not expose this instance
on a public server.

## Start Jenkins

From the repository root:

```sh
docker compose -f jenkins/docker-compose.yml up -d --build
```

Open [http://localhost:8083](http://localhost:8083). Get the initial password
with:

```sh
docker compose -f jenkins/docker-compose.yml exec jenkins \
  cat /var/jenkins_home/secrets/initialAdminPassword
```

Install the suggested plugins, then add **Docker Pipeline**, **GitHub Branch
Source**, and **JUnit** from **Manage Jenkins → Plugins**. Install
**SonarQube Scanner** only if a SonarQube stage is added later.

## Credentials

Under **Manage Jenkins → Credentials → System → Global credentials**, create:

- `github-pat`: a GitHub access token for discovering/checking out the
  repository. Public repositories may work without it; use a read-only token
  where possible.
- `ghcr-creds`: a **Username with password** credential. Use the GitHub
  username and a GitHub token with `write:packages` (and `read:packages` if
  needed). The pipeline uses it only to publish images from `main`.

Do not put tokens in this repository or in the `Jenkinsfile`.

## Create the multibranch pipeline

1. Select **New Item → Multibranch Pipeline**.
2. Under **Branch Sources**, choose GitHub, set the repository to
   `rabebhamza26/fitgoal`, and select `github-pat` if credentials are needed.
3. Keep the script path as `Jenkinsfile`, then save and run **Scan Multibranch
   Pipeline Now**.
4. For local use, configure a periodic repository scan (for example, every
   five minutes). GitHub webhooks require a publicly reachable HTTPS endpoint;
   do not expose this local Jenkins instance directly.

The pipeline runs backend verification and frontend lint, tests, and build.
For the `main` branch it also builds and pushes backend and frontend images to
GHCR using `ghcr-creds`.

## Stop Jenkins

```sh
docker compose -f jenkins/docker-compose.yml down
```

The named `jenkins_home` volume is retained. Add `-v` only if you intentionally
want to delete Jenkins configuration and data.
