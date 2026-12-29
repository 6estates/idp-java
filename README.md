6Estates idp-java
===================
A Java SDK for communicating with the 6Estates Intelligent Document Processing(IDP) Platform.

## Documentation

The documentation for the 6Estates IDP API can be found [here][apidocs].


### Supported Java Versions

This SDK requires Java 11 or later.
## Installation

### Adding idp-java with Maven.

Use the following dependency in your project to grab via Maven:

```
   <dependency>
      <groupId>com.sixestates</groupId>
      <artifactId>idp-sdk</artifactId>
      <version>8.2.12</version>
      <scope>compile</scope>
  </dependency>
```

### Obtaining the JAR

Building this version produces `target/idp-sdk-8.2.12.jar`. Published releases are listed on [GitHub Releases](https://github.com/6estates/idp-java/releases).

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
Passing `null` or a blank value restores that service's default. The examples
declare both hosts before fetching OAuth authorization. The SDK removes trailing
slashes from each base URL before appending `/customer` for IDP endpoints or
`/api/token` for OAuth. An explicit endpoint URL
set through a method such as `setSubmitUrl` or `setOauthSafeUrl` takes precedence
until cleared with `null`.

### Check authorization expiry and renew

`getIDPAuthorization` returns the remaining lifetime in `expiresIn` (seconds) and
the server's expiry timestamp in `expiration` (Unix time in milliseconds).
The SDK does not refresh Authorization automatically. Run
[`RefreshingAuthorizationExample`](src/main/java/com/sixestates/example/RefreshingAuthorizationExample.java)
from the example package using the shared example credentials.

This runnable example checks the remaining lifetime before each IDP call.
It renews up to 60 seconds before expiry by calling `getIDPAuthorization` again,
then installs the new value with `Idp.initAuthorization`. For lifetimes shorter
than two minutes, it starts renewing halfway through the lifetime.

```java
import com.sixestates.Idp;
import com.sixestates.rest.v1.quota.QuotaFetcher;
import com.sixestates.type.OauthDTO;
import com.sixestates.utils.OauthUtils;

import java.util.concurrent.TimeUnit;

public class RefreshingAuthorizationExample {
    private static final long REFRESH_MARGIN_SECONDS = 60;

    private final String clientId;
    private final String clientSecret;
    private boolean initialized;
    private long expiresAtNanos;
    private long refreshAtNanos;

    public RefreshingAuthorizationExample(String clientId, String clientSecret) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized void refreshIfNeeded() {
        long now = System.nanoTime();
        if (initialized && now - refreshAtNanos < 0) {
            return;
        }

        OauthDTO oauthDTO = OauthUtils.getIDPAuthorization(clientId, clientSecret);
        long lifetimeSeconds = oauthDTO.getData().getExpiresIn();
        if (lifetimeSeconds <= 0) {
            throw new IllegalStateException("OAuth response has no positive expiresIn value");
        }
        long lifetimeNanos = TimeUnit.SECONDS.toNanos(lifetimeSeconds);
        long marginNanos = Math.min(TimeUnit.SECONDS.toNanos(REFRESH_MARGIN_SECONDS), lifetimeNanos / 2);
        expiresAtNanos = now + lifetimeNanos;
        refreshAtNanos = expiresAtNanos - marginNanos;
        Idp.initAuthorization(oauthDTO.getData().getValue());
        initialized = true;

        System.out.println("Authorization expires at (Unix ms): " + oauthDTO.getData().getExpiration());
    }

    public synchronized long remainingSeconds() {
        if (!initialized) {
            return 0;
        }
        return Math.max(0, TimeUnit.NANOSECONDS.toSeconds(expiresAtNanos - System.nanoTime()));
    }

    public static void main(String[] ignored) {
        String idpHost = null;   // Default: https://idp-sea.6estates.com
        String oauthHost = null; // Default: https://oauth-sea.6estates.com
        Idp.setHosts(idpHost, oauthHost);

        var authorization = new RefreshingAuthorizationExample("YOUR_CLIENT_ID", "YOUR_CLIENT_SECRET");

        // Call these before every IDP request that uses this authorization.
        authorization.refreshIfNeeded();
        System.out.println("Remaining seconds: " + authorization.remainingSeconds());
        System.out.println(QuotaFetcher.fetchQuota());
    }
}
```

### Submit a document for extraction

In your application, set your OAuth credentials, the input file, and its
document type. For example, use `CBKS` for a bank statement. The submission
returns an application ID in `data` for later result queries.

```java
import com.sixestates.Idp;
import com.sixestates.rest.v1.ExtractSubmitter;
import com.sixestates.type.FileInfo;
import com.sixestates.type.OauthDTO;
import com.sixestates.type.TaskDTO;
import com.sixestates.type.TaskInfo;
import com.sixestates.utils.OauthUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ExtractQuickstart {
    public static void main(String[] ignored) throws IOException {
        String idpHost = null;   // Default: https://idp-sea.6estates.com
        String oauthHost = null; // Default: https://oauth-sea.6estates.com
        Idp.setHosts(idpHost, oauthHost);

        String clientId = "YOUR_CLIENT_ID";
        String clientSecret = "YOUR_CLIENT_SECRET";
        OauthDTO oauthDTO = OauthUtils.getIDPAuthorization(clientId, clientSecret);
        Idp.initAuthorization(oauthDTO.getData().getValue());

        Path file = Path.of("bank-statement.pdf");
        try (InputStream input = Files.newInputStream(file)) {
            TaskInfo request = TaskInfo.builder()
                    .fileInfos(List.of(new FileInfo(file.getFileName().toString(), input)))
                    .fileType("CBKS")
                    .hitl(false)
                    .build();

            TaskDTO response = ExtractSubmitter.submit(request);
            String applicationId = response.getData();
            if (response.getStatus() != 200 || applicationId == null || applicationId.isBlank()) {
                throw new IllegalStateException("Extraction submit failed: " + response.getMessage());
            }
            System.out.println("applicationId: " + applicationId);
        }
    }
}
```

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


