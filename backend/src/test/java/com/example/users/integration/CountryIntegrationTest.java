package com.example.users.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class CountryIntegrationTest extends AbstractIntegrationTest {

    // Invented place: the live API could not produce it.
    @BeforeAll
    static void stubProvider() {
        stub("/us/90210", 200, """
                {"country": "United States", "country abbreviation": "US", "post code": "90210", "places": [
                  {"place name": "Stubville", "longitude": "-1.50", "latitude": "2.50",
                   "state": "Teststate", "state abbreviation": "TS"}]}""");
        stub("/us/00000", 404, "{}");
        stub("/us/50000", 500, "{}");
        stubCountries();
    }

    @Test
    void findPostalCode_returnsPlaces() throws Exception {
        HttpResponse<String> response = send("GET", "/api/v1/countries/us/postal-codes/90210");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/json");
        assertThat(json(response)).isEqualTo(new ObjectMapper().readTree("""
                {"countryCode": "US", "country": "United States", "postalCode": "90210", "places": [
                  {"name": "Stubville", "state": "Teststate", "latitude": "2.50", "longitude": "-1.50"}]}"""));
    }

    @Test
    void findPostalCode_unknownCode() throws Exception {
        assertError(send("GET", "/api/v1/countries/us/postal-codes/00000"), 404);
    }

    @ParameterizedTest
    @CsvSource({
            "usa, 90210, isoCode",
            "u1, 90210, isoCode",
            "us, 12345678901, postalCode",
            "us, 90.210, postalCode"})
    void findPostalCode_invalidParameter(String isoCode, String postalCode, String parameter) throws Exception {
        HttpResponse<String> response = send("GET", "/api/v1/countries/" + isoCode + "/postal-codes/" + postalCode);

        assertError(response, 400);
        assertThat(json(response).get("message").asText())
                .startsWith(parameter + ": ")
                .doesNotContain("findPostalCode");
    }

    @Test
    void findPostalCode_providerFailure() throws Exception {
        HttpResponse<String> response = send("GET", "/api/v1/countries/us/postal-codes/50000");

        assertError(response, 502);
        assertThat(json(response).get("message").asText()).doesNotContain("localhost", "500");
    }

    @Test
    void findCountry_returnsCountry() throws Exception {
        HttpResponse<String> response = send("GET", "/api/v1/countries/qa");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/json");
        assertThat(json(response)).isEqualTo(new ObjectMapper().readTree("""
                {"isoCode": "QA", "name": "Stubland", "capitalCity": "Stubville", "phoneCode": "999",
                 "continentCode": "EU", "currencyCode": "STB", "flagUrl": "http://flags.test/qa.jpg",
                 "languages": [{"isoCode": "stb", "name": "Stubbish"}, {"isoCode": "tst", "name": "Testish"}]}"""));
    }

    @Test
    void findCountry_unknownCountry() throws Exception {
        assertError(send("GET", "/api/v1/countries/zz"), 404);
    }

    @ParameterizedTest
    @ValueSource(strings = {"dom", "d", "d1"})
    void findCountry_invalidIsoCode(String isoCode) throws Exception {
        HttpResponse<String> response = send("GET", "/api/v1/countries/" + isoCode);

        assertError(response, 400);
        assertThat(json(response).get("message").asText()).startsWith("isoCode: ").doesNotContain("findCountry");
    }

    @Test
    void findCountry_providerFailure() throws Exception {
        HttpResponse<String> response = send("GET", "/api/v1/countries/xx");

        assertError(response, 502);
        assertThat(json(response).get("message").asText()).doesNotContain("localhost", "500");
    }

    /** Knows QA, answers like the live service for ZZ and fails for anything else. */
    private static void stubCountries() {
        countryProvider.createContext("/", exchange -> {
            String request = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String result = request.contains(">QA<") ? """
                    <sISOCode>QA</sISOCode><sName>Stubland</sName><sCapitalCity>Stubville</sCapitalCity>
                    <sPhoneCode>999</sPhoneCode><sContinentCode>EU</sContinentCode>
                    <sCurrencyISOCode>STB</sCurrencyISOCode><sCountryFlag>http://flags.test/qa.jpg</sCountryFlag>
                    <Languages><tLanguage><sISOCode>stb</sISOCode><sName>Stubbish</sName></tLanguage>
                    <tLanguage><sISOCode>tst</sISOCode><sName>Testish</sName></tLanguage></Languages>"""
                    : request.contains(">ZZ<")
                    ? "<sISOCode/><sName>Country not found in the database</sName><Languages/>"
                    : null;
            byte[] body = (result == null ? "failure" : """
                    <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"><soap:Body>
                    <FullCountryInfoResponse xmlns="http://www.oorsprong.org/websamples.countryinfo">
                    <FullCountryInfoResult>%s</FullCountryInfoResult>
                    </FullCountryInfoResponse></soap:Body></soap:Envelope>""".formatted(result))
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/xml; charset=utf-8");
            exchange.sendResponseHeaders(result == null ? 500 : 200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }

    private static void stub(String path, int status, String json) {
        postalCodeProvider.createContext(path, exchange -> {
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }
}
