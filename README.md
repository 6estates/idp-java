6Estates idp-java
===================
A Java SDK for communicating with the 6Estates Intelligent Document Processing(IDP) Platform.

## Documentation

The documentation for the 6Estates IDP API can be found [here][apidocs].


### Supported Java Versions

This library supports the following Java implementations:

* OpenJDK 8
* OpenJDK 11
* OracleJDK 8
* OracleJDK 11

For Java 8 support, use idp-sdk major version 8.X.X.
## Installation

### Adding idp-java with Maven.

Use the following dependency in your project to grab via Maven:

```
   <dependency>
      <groupId>com.sixestates</groupId>
      <artifactId>idp-sdk</artifactId>
      <version>8.2.11</version>
      <scope>compile</scope>
  </dependency>
```

### Obtaining the JAR

Building this version produces `target/idp-sdk-8.2.11.jar`. Published releases are listed on [GitHub Releases](https://github.com/6estates/idp-java/releases).

### Building from source code 

The following is how you can build the jar from source code,

    $ git clone https://github.com/6estates/idp-java.git
    $ cd idp-java
    $ mvn install       # Requires maven, download from https://maven.apache.org/download.html

If you want to build your own .jar, execute the following from within the cloned directory:

    $ mvn install

If you run into trouble with local tests, use:

    $ mvn install -Dmaven.test.skip=true

## Quickstart

### Initialize the 6Estates IDP Client

Obtain an OAuth 2.0 client ID and client secret from 6Estates. Pass the credentials
directly to OAuth and initialize the client before calling the IDP REST APIs.

```java
OauthDTO oauthDTO = OauthUtils.getIDPAuthorization(clientId, clientSecret);
Idp.initAuthorization(oauthDTO.getData().getValue());
```

### Configure the service hosts

The default IDP host is `https://idp-sea.6estates.com` and the default OAuth host is
`https://oauth-sea.6estates.com`. To use another deployment, configure its base
URLs before calling `OauthUtils.getIDPAuthorization`.

```java
Idp.setHosts("https://idp.example.com", "https://oauth.example.com");
```

Use `Idp.setIdpHost` or `Idp.setOauthHost` to change one host independently.
Passing `null` or a blank value restores that service's default. The SDK appends
`/customer` for IDP endpoints and `/api/token` for OAuth. An explicit endpoint URL
set through a method such as `setSubmitUrl` or `setOauthSafeUrl` takes precedence
until cleared with `null`.

### Run all API examples

Run `com.sixestates.example.AllApisExample` from the project root without program
arguments. Configure OAuth credentials in
[`ExampleCredentials.java`](src/main/java/com/sixestates/example/ExampleCredentials.java)
or set `IDP_CLIENT_ID` and `IDP_CLIENT_SECRET`. The example uses the
`FILE_PATH` constant, which defaults to `src/main/resources/files/CBKS.pdf`.

To pass credentials, hosts, and the file from Java:

```java
AllApisExample.run(clientId, clientSecret, idpHost, oauthHost, Path.of("test.pdf"), null);
```

Pass `null` for either host to use the corresponding current `Idp` configuration.
The last parameter is an optional, eligible task ID for testing HITL conversion.
For credentials, nonblank method arguments take precedence over the environment
variables. If neither supplies a value, the example uses the editable `"xxxx"`
placeholder in `ExampleCredentials.java`.

- The runner uses the `applicationId` returned in each asynchronous submission's
  `data` field to poll status every 30 seconds for up to 10 minutes, then retrieves
  or downloads results when ready.
  Ordinary extraction returns its status from the result endpoint. FS Agent checks
  status once for the new application and tests export separately with a completed
  application ID.
- Split Extraction uses `groupId=17`, `detectMode=1`, and `extractMode=0`.
  Document Agent uses `MYTE`.
- FaaS uses `informationType=0`. It retrieves and exports the finished result
  before testing file addition on the same FaaS application ID.
- The runner uses one input file for the upload examples and does not enable HITL
  on submissions. FaaS wraps a non-ZIP input in a temporary ZIP.
- The aggregate example sends a sample JSON callback to a local listener. To receive
  a service callback, set `CALLBACK_URL` in `CallBackSocketServerExample` and run it.
  The local listener uses port 8080.

### Individual examples

The example entry points use the shared credentials in `ExampleCredentials.java`.
To include HITL conversion in `ExtHistoryExample`, set its `HITL_APPLICATION_ID`.

| Example | API operations |
| --- | --- |
| [OauthExample](src/main/java/com/sixestates/example/OauthExample.java) | Fetch OAuth authorization |
| [Example](src/main/java/com/sixestates/example/Example.java) | Submit and query an extraction task |
| [ExtHistoryExample](src/main/java/com/sixestates/example/ExtHistoryExample.java) | Query extraction history and convert a task to HITL |
| [FaasExample](src/main/java/com/sixestates/example/FaasExample.java) | Submit, query, export, and add a file |
| [DocAgentExample](src/main/java/com/sixestates/example/DocAgentExample.java) | Submit, query, and export |
| [SplitExtExample](src/main/java/com/sixestates/example/SplitExtExample.java) | Submit, query, and download |
| [SyncCardExample](src/main/java/com/sixestates/example/SyncCardExample.java) | Extract card fields |
| [QuotaExample](src/main/java/com/sixestates/example/QuotaExample.java) | Query quota |
| [CDMExample](src/main/java/com/sixestates/example/CDMExample.java) | Submit, query, and download ZIP and Excel results |
| [DigitizationExample](src/main/java/com/sixestates/example/DigitizationExample.java) | Submit, query, and download a document |
| [FsAgentExample](src/main/java/com/sixestates/example/FsAgentExample.java) | Submit, query the returned application ID, and export a completed application |
| [AIChatExample](src/main/java/com/sixestates/example/AIChatExample.java) | Request a chat completion with `model_6e_ext_v5_6_l` |
| [CustomHTTPClientExample](src/main/java/com/sixestates/example/CustomHTTPClientExample.java) | Query quota with custom HTTP timeouts |
| [CallBackSocketServerExample](src/main/java/com/sixestates/example/CallBackSocketServerExample.java) | Submit one extraction task and receive its callback |

### Receive extraction results by callback

When a task supplies a callback URL, IDP sends its task status to that URL.
See the [callback documentation][callbackdocs] for the supported modes.

#### CallBack Springboot Controller with Authenticate
``` java
@Controller
public class CallBackController {
  public static final String SIGNATURE_HEADER = "Idp-Signature";
  
  @RequestMapping(value = "/", method = RequestMethod.POST, produces = "application/json;charset=UTF-8")
  @ResponseBody
  public ResponseEntity mode0or1CallBack(HttpServletRequest request) {
      String signHeader = request.getHeader(SIGNATURE_HEADER);
      String payload = IOUtils.readStreamAsString(request.getInputStream(), "UTF-8");
      //Using the following method if you need to authenticate your API 
      SignatureUtil.verifyAppHeader(payload.getBytes(), signHeader, "XXX");
      System.out.println("Receive a callback request!");
      System.out.println("Callback body: " + jsonStr); 
      return ResponseEntity.ok(200);
  }

  @RequestMapping(value = "/mode2")
  @ResponseBody
  public ResponseEntity mode2CallBack(@RequestParam("file") MultipartFile file, @RequestParam("result") MultipartFile json) {
      try {
          System.out.println("Receive a callback request!");
          // Receive the result json file
          String jsonStr = new String(json.getBytes());
          System.out.println("Callback body: " + jsonStr);

          // Receive the file bytes
          System.out.println("Callback fileName: " + file.getOriginalFilename());
          byte[] fileBytes = file.getBytes();
          
          //Using the following method if you need to authenticate your API 
          SignatureUtil.verifyAppHeaderForMode2(json.getBytes(), file.getBytes(), signHeader, "XXX");
          return ResponseEntity.ok(200);
          } catch (IOException e) {
              e.printStackTrace();
              return ResponseEntity.ok(500);
          }
  }
  
  @RequestMapping(value = "/mode3")
  @ResponseBody
  public ResponseEntity mode3CallBack(@RequestParam("file") MultipartFile file, 
                                      @RequestParam("result") MultipartFile json, 
                                      @RequestParam MultipartFile resultInExcel,
                                      @RequestParam MultipartFile resultInJson) {
      try {
          System.out.println("Receive a callback request!");
          // Receive the result json file
          String jsonStr = new String(json.getBytes());
          System.out.println("Callback body: " + jsonStr);

          // Receive the file bytes
          System.out.println("Callback fileName: " + file.getOriginalFilename());
          byte[] fileBytes = file.getBytes();
          
          //Using the following method if you need to authenticate your API 
          SignatureUtil.verifyAppHeaderForMode3(json.getBytes(), file.getBytes(), 
                  resultInExcel.getBytes(), resultInJson.getBytes(), signHeader, "XXX");
          return ResponseEntity.ok(200);
          } catch (IOException e) {
              e.printStackTrace();
              return ResponseEntity.ok(500);
          }
  }
}
```

[apidocs]: https://idp-sea.6estates.com/docs#/
[callbackdocs]: https://idp-sea.6estates.com/docs#/extract/extraction?id=_212-callback-process


