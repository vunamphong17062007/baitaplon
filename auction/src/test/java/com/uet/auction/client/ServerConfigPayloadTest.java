package com.uet.auction.client;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ServerConfig.payload() – Phân tích phản hồi từ server")
class ServerConfigPayloadTest {

    @Test
    @DisplayName("Trích payload sau dấu ';' đầu tiên – trường hợp SUCCESS")
    void payloadExtractsDataAfterFirstSemicolon() {
        assertEquals("12345", ServerConfig.payload("SUCCESS;12345"));
    }

    @Test
    @DisplayName("Trích payload sau dấu ';' đầu tiên – trường hợp FAIL")
    void payloadExtractsErrorMessage() {
        assertEquals("Sai tài khoản hoặc mật khẩu",
                ServerConfig.payload("FAIL;Sai tài khoản hoặc mật khẩu"));
    }

    @Test
    @DisplayName("Không có dấu ';' → trả về chuỗi rỗng")
    void payloadReturnsEmptyWhenNoSemicolon() {
        assertEquals("", ServerConfig.payload("FAIL"));
    }

    @Test
    @DisplayName("null → trả về chuỗi rỗng (không ném exception)")
    void payloadHandlesNull() {
        assertEquals("", ServerConfig.payload(null));
    }

    @Test
    @DisplayName("Nhiều dấu ';' → trả về toàn bộ phần sau dấu ';' đầu tiên")
    void payloadWithMultipleSemicolonsReturnsRemainder() {
        // Giao thức: "SUCCESS;id#name#price#time#..." – phần sau ';' đầu là toàn bộ data
        String response = "SUCCESS;1#TEEST1#1000#2026-06-01 12:00:00#seller";
        assertEquals("1#TEEST1#1000#2026-06-01 12:00:00#seller",
                ServerConfig.payload(response));
    }

    @Test
    @DisplayName("Chuỗi rỗng sau ';' → trả về chuỗi rỗng")
    void payloadEmptyAfterSemicolon() {
        assertEquals("", ServerConfig.payload("SUCCESS;"));
    }

    @Test
    @DisplayName("Chuỗi hoàn toàn rỗng → trả về chuỗi rỗng")
    void payloadEmptyString() {
        assertEquals("", ServerConfig.payload(""));
    }

    @Test
    @DisplayName("Payload chứa dữ liệu nhiều sản phẩm phân tách bằng ';'")
    void payloadMultipleItems() {
        String response = "SUCCESS;item1;item2;item3";
        assertEquals("item1;item2;item3", ServerConfig.payload(response));
    }
}
