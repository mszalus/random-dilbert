package com.mszalus.dilbert;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class RandomDilbertControllerTest {

    private final RandomDilbertController controller = new RandomDilbertController();

    @Test
    void getRandomDilbert_success_returnsImageUrl() throws IOException {
        Document document = Jsoup.parse(
                "<html><body><img class='img-comic' src='https://assets.amuniversal.com/dilbert123.gif'></body></html>");

        try (MockedStatic<Jsoup> jsoupMock = mockStatic(Jsoup.class)) {
            Connection connection = mock(Connection.class);
            jsoupMock.when(() -> Jsoup.connect(anyString())).thenReturn(connection);
            when(connection.get()).thenReturn(document);

            ResponseEntity<Map<String, String>> response = controller.getRandomDilbert();

            assertEquals(HttpStatus.OK, response.getStatusCode());
            assertEquals("https://assets.amuniversal.com/dilbert123.gif", response.getBody().get("url"));
        }
    }

    @Test
    void getRandomDilbert_noImageElement_returns404() throws IOException {
        Document document = Jsoup.parse("<html><body><p>No comic here</p></body></html>");

        try (MockedStatic<Jsoup> jsoupMock = mockStatic(Jsoup.class)) {
            Connection connection = mock(Connection.class);
            jsoupMock.when(() -> Jsoup.connect(anyString())).thenReturn(connection);
            when(connection.get()).thenReturn(document);

            ResponseEntity<Map<String, String>> response = controller.getRandomDilbert();

            assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        }
    }

    @Test
    void getRandomDilbert_ioException_returns500() throws IOException {
        try (MockedStatic<Jsoup> jsoupMock = mockStatic(Jsoup.class)) {
            Connection connection = mock(Connection.class);
            jsoupMock.when(() -> Jsoup.connect(anyString())).thenReturn(connection);
            when(connection.get()).thenThrow(new IOException("Connection refused"));

            ResponseEntity<Map<String, String>> response = controller.getRandomDilbert();

            assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        }
    }

    @Test
    void getRandomDilbert_usesHttpsAndCorrectUrlFormat() throws IOException {
        Document document = Jsoup.parse(
                "<html><body><img class='img-comic' src='test.gif'></body></html>");

        try (MockedStatic<Jsoup> jsoupMock = mockStatic(Jsoup.class)) {
            Connection connection = mock(Connection.class);
            jsoupMock.when(() -> Jsoup.connect(anyString())).thenReturn(connection);
            when(connection.get()).thenReturn(document);

            controller.getRandomDilbert();

            jsoupMock.verify(() -> Jsoup.connect(argThat(url ->
                    url.startsWith("https://dilbert.com/strip/")
                            && url.matches(".*\\d{4}-\\d{2}-\\d{2}$")
            )));
        }
    }
}
