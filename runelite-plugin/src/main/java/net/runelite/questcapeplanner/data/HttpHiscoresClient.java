package net.runelite.questcapeplanner.data;

import com.questcape.core.hiscores.HiscoresFormatException;
import com.questcape.core.hiscores.HiscoresParser;
import com.questcape.core.hiscores.RuneScapeName;
import com.questcape.core.model.PlayerStats;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Fetches the official OSRS highscores "lite" feed over HTTPS using the JDK HTTP client.
 * Call from a background thread.
 */
public final class HttpHiscoresClient implements HiscoresClient {
    static final String ENDPOINT =
            "https://secure.runescape.com/m=hiscore_oldschool/index_lite.ws?player=";
    static final String USER_AGENT = "QuestCapePlanner-RuneLite/1.0";
    static final int CONNECT_TIMEOUT_MS = 10_000;
    static final int READ_TIMEOUT_MS = 15_000;
    static final int MAX_RESPONSE_BYTES = 64 * 1024;

    private final HiscoresParser parser = new HiscoresParser();

    @Override
    public PlayerStats fetch(String username) throws HiscoresLookupException {
        String normalized = RuneScapeName.normalize(username);
        if (!RuneScapeName.isValid(normalized)) {
            throw HiscoresLookupException.invalidName();
        }

        HttpURLConnection connection = null;
        try {
            String encoded;
            try {
                encoded = URLEncoder.encode(normalized, StandardCharsets.UTF_8.name());
            } catch (UnsupportedEncodingException e) {
                throw new IllegalStateException("UTF-8 is always supported", e);
            }
            URL url = new URL(ENDPOINT + encoded);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty("Accept", "text/plain");
            connection.setRequestProperty("User-Agent", USER_AGENT);

            int status = connection.getResponseCode();
            if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                throw HiscoresLookupException.notFound(normalized);
            }
            if (status == HttpURLConnection.HTTP_FORBIDDEN || status == 429) {
                throw new HiscoresLookupException(HiscoresLookupException.Reason.REJECTED,
                        "Jagex rejected the highscores request. Check the name and try again in a moment.");
            }
            if (status != HttpURLConnection.HTTP_OK) {
                throw new HiscoresLookupException(HiscoresLookupException.Reason.SERVER,
                        "The OSRS highscores are having trouble right now (HTTP " + status + "). Try again shortly.");
            }

            String body;
            try (InputStream in = connection.getInputStream()) {
                body = readBody(in);
            }
            return parser.parse(body);
        } catch (HiscoresLookupException e) {
            throw e;
        } catch (HiscoresFormatException e) {
            throw new HiscoresLookupException(HiscoresLookupException.Reason.INVALID_RESPONSE,
                    "Jagex returned an unexpected highscores response. Try again shortly.", e);
        } catch (IOException e) {
            throw new HiscoresLookupException(HiscoresLookupException.Reason.NETWORK,
                    "Couldn't reach the OSRS highscores. Check your connection and try again.", e);
        } catch (IllegalArgumentException e) {
            throw new HiscoresLookupException(HiscoresLookupException.Reason.INVALID_RESPONSE,
                    "Couldn't read the highscores response. Check the username and try again.", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String readBody(InputStream in)
            throws IOException, HiscoresLookupException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int total = 0;
        int read;
        while ((read = in.read(buffer)) != -1) {
            total += read;
            if (total > MAX_RESPONSE_BYTES) {
                throw new HiscoresLookupException(HiscoresLookupException.Reason.INVALID_RESPONSE,
                        "Jagex returned an unexpectedly large highscores response.");
            }
            out.write(buffer, 0, read);
        }
        return out.toString(StandardCharsets.UTF_8.name());
    }
}
