### Run ShenYu By docker-compose

This internal branch disables Actuator and the image/template HTTP healthchecks.
This generic template only orders container startup; configure deployment-level
TCP probes or application-specific checks when readiness monitoring is required.
The Ubuntu-based internal deployment under `deploy/unicom-272` already provides
local TCP probes for ports 9095 and 9195.

1. Execute the install-script.

```shell
$ curl -O https://raw.githubusercontent.com/apache/shenyu/master/shenyu-dist/shenyu-docker-compose-dist/src/main/resources/install.sh

$ sh ./install.sh ${version} #please replace the ${version}, such as v2.4.2 or latest
```

2. Modify the configuration file.

3. Start docker-compose

```shell
docker-compose -f ./docker-compose.yaml up -d
# if docker version > 1.25.5 ，use docker compose command
docker compose -f ./docker-compose.yaml up -d
```
