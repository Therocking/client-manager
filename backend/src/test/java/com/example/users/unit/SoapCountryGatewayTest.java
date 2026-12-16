package com.example.users.unit;

import com.example.users.domain.gateway.ExternalServiceException;
import com.example.users.domain.model.Country;
import com.example.users.infrastructure.external.SoapCountryGateway;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.ConnectException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SoapCountryGatewayTest {

    private static final String DOMINICAN_REPUBLIC = """
            <sISOCode>DO</sISOCode><sName>Dominican Republic</sName><sCapitalCity>Santo Domingo</sCapitalCity>
            <sPhoneCode>1809</sPhoneCode><sContinentCode>AM</sContinentCode><sCurrencyISOCode>DOP</sCurrencyISOCode>
            <sCountryFlag>http://flags.test/do.jpg</sCountryFlag>
            <Languages><tLanguage><sISOCode>spa</sISOCode><sName>Spanish</sName></tLanguage>
            <tLanguage><sISOCode>eng</sISOCode><sName>English</sName></tLanguage></Languages>""";

    private HttpServer provider;
    private SoapCountryGateway gateway;
    private volatile int status;
    private volatile String contentType;
    private volatile String body;
    private volatile String request;

    @BeforeEach
    void startProvider() throws Exception {
        provider = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        provider.createContext("/", exchange -> {
            String received = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            request = received;
            String requestedCode = received.replaceAll("(?s).*?sCountryISOCode>([^<]*)<.*", "$1");
            byte[] bytes = body.replace("{requested}", requestedCode).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        provider.start();
        gateway = new SoapCountryGateway("http://localhost:" + provider.getAddress().getPort());
    }

    @AfterEach
    void stopProvider() {
        provider.stop(0);
    }

    @Test
    void find_knownCountry() {
        answer(200, "text/xml; charset=utf-8", result(DOMINICAN_REPUBLIC));

        assertThat(gateway.find("do")).contains(new Country("DO", "Dominican Republic", "Santo Domingo", "1809",
                "AM", "DOP", "http://flags.test/do.jpg",
                List.of(new Country.Language("spa", "Spanish"), new Country.Language("eng", "English"))));
        assertThat(request).contains("FullCountryInfo", "sCountryISOCode>DO<");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void find_unknownCountry(String blankCode) {
        answer(200, "text/xml", result("<sISOCode>" + blankCode
                + "</sISOCode><sName>Country not found in the database</sName><Languages/>"));

        assertThat(gateway.find("zz")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"500, <faultcode>soap:Server</faultcode><faultstring>Boom</faultstring>",
            "200, <faultcode>soap:Server</faultcode><faultstring>Boom</faultstring>",
            "500, <faultcode>soap:Server</faultcode><faultstring>Boom</faultstring><detail><reason>Down</reason></detail>",
            "500, <faultstring>Fault without its code</faultstring>"})
    void find_soapFault(int faultStatus, String fault) {
        answer(faultStatus, "text/xml", envelope("<soap:Fault>" + fault + "</soap:Fault>"));

        assertProviderFailure();
    }

    @ParameterizedTest
    @CsvSource({
            "200, text/html, <html></html>",
            "200, text/xml, <html></html>",
            "200, text/xml, not xml",
            "200, text/xml, ''",
            "500, text/html, <html></html>",
            "503, text/plain, down"})
    void find_notASoapAnswer(int answerStatus, String type, String text) {
        answer(answerStatus, type, text);

        assertProviderFailure();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "<FullCountryInfoResponse xmlns='http://www.oorsprong.org/websamples.countryinfo'/>",
            "<Other xmlns='http://www.oorsprong.org/websamples.countryinfo'/>"})
    void find_unusableSoapBody(String soapBody) {
        answer(200, "text/xml", envelope(soapBody));

        assertProviderFailure();
    }

    @Test
    void find_connectionRefused() {
        provider.stop(0);

        assertThatThrownBy(() -> gateway.find("do"))
                .isInstanceOf(ExternalServiceException.class)
                .hasRootCauseInstanceOf(ConnectException.class);
    }

    @Test
    void find_concurrentCallsDoNotMixAnswers() {
        answer(200, "text/xml", result("<sISOCode>{requested}</sISOCode><Languages/>"));

        assertThat(IntStream.range(0, 200).parallel()
                .mapToObj(i -> "" + (char) ('a' + i % 26) + (char) ('a' + i / 26))
                .filter(code -> !gateway.find(code).orElseThrow().isoCode().equals(code.toUpperCase(Locale.ROOT))))
                .isEmpty();
    }

    private void assertProviderFailure() {
        assertThatThrownBy(() -> gateway.find("do")).isInstanceOf(ExternalServiceException.class);
    }

    private void answer(int status, String contentType, String body) {
        this.status = status;
        this.contentType = contentType;
        this.body = body;
    }

    private static String result(String fields) {
        return envelope("<FullCountryInfoResponse xmlns=\"http://www.oorsprong.org/websamples.countryinfo\">"
                + "<FullCountryInfoResult>" + fields + "</FullCountryInfoResult></FullCountryInfoResponse>");
    }

    private static String envelope(String soapBody) {
        return "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body>"
                + soapBody + "</soap:Body></soap:Envelope>";
    }
}
