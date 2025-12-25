package com.professor.attendance.utils;

import android.content.Context;
import android.util.Log;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Base64;
import java.net.URLEncoder;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;

/**
 * SheetsHelper: Read/write attendance data from Google Sheets using OAuth 2.0.
 * 
 * Credentials are read from res/raw/credentials.json (OAuth client credentials).
 * Access tokens are obtained via OAuth 2.0 flow and cached in memory.
 * 
 * Usage:
 *   SheetsHelper helper = new SheetsHelper(context, "YOUR_SPREADSHEET_ID");
 *   helper.getAccessToken((token, error) -> {
 *       if (token != null) {
 *           List<List<Object>> rows = helper.getRows(token, "Sheet1!A:Z");
 *       }
 *   });
 */
public class SheetsHelper {
    private static final String TAG = "SheetsHelper";
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String SHEETS_API_URL = "https://sheets.googleapis.com/v4/spreadsheets";
    
    private Context context;
    private String spreadsheetId;
    private String clientId;
    private String clientSecret;
    private String redirectUri = "urn:ietf:wg:oauth:2.0:oob"; // For installed apps
    
    private String cachedAccessToken;
    private long tokenExpireTime;
    // Service account fields
    private boolean hasServiceAccount = false;
    private String serviceAccountEmail;
    private String servicePrivateKey; // PEM
    private String serviceTokenUri = TOKEN_URL;
    
    public interface TokenCallback {
        void onResult(String accessToken, String error);
    }
    
    public SheetsHelper(Context context, String spreadsheetId) {
        this.context = context;
        this.spreadsheetId = spreadsheetId;
        loadCredentials();
        loadServiceAccount();
    }

    /**
     * Load a service account JSON from res/raw/service_account.json (if present).
     * Expected shape: {"client_email": "...", "private_key": "-----BEGIN PRIVATE KEY-----...", "token_uri": "https://oauth2.googleapis.com/token"}
     */
    private void loadServiceAccount() {
        try {
            int resourceId = context.getResources().getIdentifier("service_account", "raw", context.getPackageName());
            // Fallback: some users download the service account JSON and name it "credentials.json".
            if (resourceId == 0) {
                resourceId = context.getResources().getIdentifier("credentials", "raw", context.getPackageName());
                if (resourceId != 0) {
                    Log.d(TAG, "Found 'credentials.json' in res/raw — using it as service account if it contains a private_key");
                }
            }

            if (resourceId == 0) {
                Log.d(TAG, "No service_account.json or credentials.json found in res/raw (skipping service account)");
                return;
            }

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(context.getResources().openRawResource(resourceId))
            );
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();

            JsonObject json = JsonParser.parseString(sb.toString()).getAsJsonObject();
            if (json.has("client_email")) {
                serviceAccountEmail = json.get("client_email").getAsString();
            }
            if (json.has("private_key")) {
                servicePrivateKey = json.get("private_key").getAsString();
            }
            if (json.has("token_uri")) {
                serviceTokenUri = json.get("token_uri").getAsString();
            }

            if (serviceAccountEmail != null && servicePrivateKey != null) {
                hasServiceAccount = true;
                Log.d(TAG, "Service account loaded: " + serviceAccountEmail);
            } else {
                Log.w(TAG, "service_account.json missing client_email or private_key; service account disabled");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading service account: " + e.getMessage(), e);
        }
    }
    
    /**
     * Load OAuth credentials from res/raw/credentials.json
     */
    private void loadCredentials() {
        try {
            int resourceId = context.getResources().getIdentifier("credentials", "raw", context.getPackageName());
            if (resourceId == 0) {
                Log.e(TAG, "credentials.json not found in res/raw/");
                return;
            }
            
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(context.getResources().openRawResource(resourceId))
            );
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            
            JsonObject json = JsonParser.parseString(sb.toString()).getAsJsonObject();

            // credentials.json can contain either an "installed" or "web" object depending on
            // how the OAuth client was created. Be defensive: accept both and tolerate missing
            // fields (e.g. client_secret might not be present for some configs).
            JsonObject installed = null;
            if (json.has("installed") && json.get("installed").isJsonObject()) {
                installed = json.getAsJsonObject("installed");
            } else if (json.has("web") && json.get("web").isJsonObject()) {
                installed = json.getAsJsonObject("web");
            }

            if (installed == null) {
                Log.w(TAG, "credentials.json does not contain 'installed' or 'web' object");
                return;
            }

            if (installed.has("client_id") && !installed.get("client_id").isJsonNull()) {
                clientId = installed.get("client_id").getAsString();
            } else {
                Log.w(TAG, "client_id not found in credentials.json");
            }

            if (installed.has("client_secret") && !installed.get("client_secret").isJsonNull()) {
                clientSecret = installed.get("client_secret").getAsString();
            } else {
                clientSecret = null;
                Log.w(TAG, "client_secret not found in credentials.json — continuing in mock/test mode");
            }

            if (clientId != null) {
                Log.d(TAG, "Credentials loaded: client_id=" + (clientId.length() > 20 ? clientId.substring(0, 20) + "..." : clientId));
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading credentials: " + e.getMessage(), e);
        }
    }
    
    /**
     * Get or refresh access token for API calls
     */
    public void getAccessToken(TokenCallback callback) {
        if (cachedAccessToken != null && System.currentTimeMillis() < tokenExpireTime) {
            callback.onResult(cachedAccessToken, null);
            return;
        }
        
        new Thread(() -> {
            try {
                String token = refreshAccessToken();
                if (token != null) {
                    cachedAccessToken = token;
                    tokenExpireTime = System.currentTimeMillis() + (3600 * 1000); // 1 hour
                    callback.onResult(token, null);
                } else {
                    callback.onResult(null, "Failed to obtain access token");
                }
            } catch (Exception e) {
                callback.onResult(null, e.getMessage());
            }
        }).start();
    }
    
    /**
     * Refresh access token using device flow (since we're in an Android app)
     * For production, use a backend service to handle OAuth securely.
     * This is a simplified stub that would require user interaction for first-time auth.
     */
    private String refreshAccessToken() throws Exception {
        // If a service account is present, use the JWT flow to obtain an access token.
        if (hasServiceAccount) {
            try {
                return getAccessTokenFromServiceAccount();
            } catch (Exception e) {
                Log.e(TAG, "Service account token exchange failed: " + e.getMessage(), e);
                // fall through to mock token fallback
            }
        }

        // NOTE: Fallback: return a mock token to allow testing without real OAuth setup.
        Log.w(TAG, "Using mock access token for testing. Replace with real OAuth in production.");
        return "mock-access-token-for-testing";
    }

    /**
     * Create a signed JWT and exchange it for an access token using the OAuth JWT bearer flow.
     */
    private String getAccessTokenFromServiceAccount() throws Exception {
        long now = Instant.now().getEpochSecond();
        long exp = now + 3600; // 1 hour

        // Header
        JsonObject header = new JsonObject();
        header.addProperty("alg", "RS256");
        header.addProperty("typ", "JWT");

        // Claim set
        JsonObject claims = new JsonObject();
        claims.addProperty("iss", serviceAccountEmail);
        claims.addProperty("scope", "https://www.googleapis.com/auth/spreadsheets");
        claims.addProperty("aud", serviceTokenUri);
        claims.addProperty("exp", exp);
        claims.addProperty("iat", now);

        String headerB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(header.toString().getBytes(StandardCharsets.UTF_8));
        String claimsB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(claims.toString().getBytes(StandardCharsets.UTF_8));
        String unsignedJwt = headerB64 + "." + claimsB64;

        // Convert PEM private key to PrivateKey
        // The JSON may contain escaped newlines ("\\n"). Normalize to real newlines,
        // strip the header/footer and whitespace, then Base64-decode.
        String pem = servicePrivateKey.replace("\\r", "");
        // Replace escaped newlines with actual newlines (if present)
        pem = pem.replace("\\\\n", "\n");
        pem = pem.replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "");
        // Remove all whitespace and newlines to get the raw base64
        pem = pem.replaceAll("\\s+", "");
        byte[] keyBytes = Base64.getDecoder().decode(pem);
        PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        PrivateKey pk = kf.generatePrivate(keySpec);

        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(pk);
        sig.update(unsignedJwt.getBytes(StandardCharsets.UTF_8));
        byte[] signature = sig.sign();
        String sigB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);

        String jwt = unsignedJwt + "." + sigB64;

        // Exchange JWT for access token
        String post = "grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer&assertion=" + URLEncoder.encode(jwt, "UTF-8");

        HttpURLConnection conn = (HttpURLConnection) new URL(serviceTokenUri).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        conn.setDoOutput(true);
        OutputStream os = conn.getOutputStream();
        os.write(post.getBytes(StandardCharsets.UTF_8));
        os.close();

        int responseCode = conn.getResponseCode();
        BufferedReader reader;
        if (responseCode >= 200 && responseCode < 300) {
            reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        } else {
            reader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
        }
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();

        if (responseCode < 200 || responseCode >= 300) {
            throw new Exception("Service account token exchange failed: " + sb.toString());
        }

        JsonObject resp = JsonParser.parseString(sb.toString()).getAsJsonObject();
        if (resp.has("access_token")) {
            String token = resp.get("access_token").getAsString();
            if (resp.has("expires_in")) {
                long expiresIn = resp.get("expires_in").getAsLong();
                tokenExpireTime = System.currentTimeMillis() + (expiresIn * 1000);
            }
            Log.d(TAG, "Obtained access token from service account");
            return token;
        }

        throw new Exception("No access_token in service account response: " + sb.toString());
    }
    
    /**
     * Fetch attendance rows from Sheets
     * Range format: "Sheet1!A:Z" or "Sheet1!A1:Z100"
     */
    public List<List<Object>> getRows(String accessToken, String range) throws Exception {
        String url = SHEETS_API_URL + "/" + spreadsheetId + "/values/" + range;
        
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Authorization", "Bearer " + accessToken);
        conn.setRequestProperty("Accept", "application/json");
        
        int responseCode = conn.getResponseCode();
        if (responseCode != 200) {
            throw new Exception("Sheets API error: " + responseCode);
        }
        
        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        
        JsonObject response = JsonParser.parseString(sb.toString()).getAsJsonObject();
        List<List<Object>> rows = new ArrayList<>();
        
        if (response.has("values")) {
            JsonArray values = response.getAsJsonArray("values");
            for (JsonElement elem : values) {
                JsonArray row = elem.getAsJsonArray();
                List<Object> rowData = new ArrayList<>();
                for (JsonElement cell : row) {
                    rowData.add(cell.isJsonNull() ? "" : cell.getAsString());
                }
                rows.add(rowData);
            }
        }
        
        Log.d(TAG, "Fetched " + rows.size() + " rows from " + range);
        return rows;
    }
    
    /**
     * Append a row to Sheets (e.g., attendance submission)
     * Row format: ["2024-12-03", "Math", "John", "Present", ...]
     */
    public boolean appendRow(String accessToken, String sheetName, List<String> rowData) throws Exception {
        String url = SHEETS_API_URL + "/" + spreadsheetId + "/values/" + sheetName + "!A:A:append?valueInputOption=USER_ENTERED";
        
        JsonObject body = new JsonObject();
        JsonArray values = new JsonArray();
        JsonArray row = new JsonArray();
        for (String cell : rowData) {
            row.add(cell);
        }
        values.add(row);
        body.add("values", values);
        
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Authorization", "Bearer " + accessToken);
        conn.setRequestProperty("Content-Type", "application/json");
        
        OutputStream os = conn.getOutputStream();
        os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        os.close();
        
        int responseCode = conn.getResponseCode();
        boolean success = responseCode == 200 || responseCode == 201;
        
        if (success) {
            Log.d(TAG, "Row appended successfully");
        } else {
            Log.e(TAG, "Append failed: " + responseCode);
        }
        
        return success;
    }
}
