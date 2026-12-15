# Hosted Payment Form

Build a simple checkout form to collect payment details. Included are some basic
build and run scripts you can use to start up the application.

## Running the sample

1. Build the server

~~~
mvn package
~~~

2. Configure your Zuora OAuth client credentials as environment variables. Do not hardcode them in the source.

| Variable | Required | Description |
|---|---|---|
| `ZUORA_CLIENT_ID` | Yes | OAuth client ID |
| `ZUORA_CLIENT_SECRET` | Yes | OAuth client secret |
| `ZUORA_ENV` | No | Zuora environment. One of `SBX` (default), `SBX_NA`, `SBX_EU`, `CSBX`, `CSBX_EU`, `CSBX_AP`, `PROD`, `PROD_NA`, `PROD_EU`, `PROD_AP` |
| `ZUORA_DEBUG` | No | Set to `true` to enable SDK debug logging. **Warning:** debug logs include the OAuth client secret; use only for local troubleshooting and never share the output. |

~~~
export ZUORA_CLIENT_ID=<your-client-id>
export ZUORA_CLIENT_SECRET=<your-client-secret>
export ZUORA_ENV=SBX
~~~

3. Run the server

~~~
java -cp target/sample-jar-with-dependencies.jar com.zuora.sample.Server
~~~

4. Go to [http://localhost:8888/checkout.html](http://localhost:8888/checkout.html)