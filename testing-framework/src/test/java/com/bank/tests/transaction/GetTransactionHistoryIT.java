package com.bank.tests.transaction;

import com.bank.api.assertions.ErrorAssertions;
import com.bank.api.assertions.ResponseAssertions;
import com.bank.api.assertions.TransactionAssertions;
import com.bank.api.client.TransactionClient;
import com.bank.api.data.TransactionDataFactory;
import com.bank.api.dto.TransactionType;
import com.bank.api.dto.request.TransactionRequest;
import com.bank.api.dto.response.ErrorResponse;
import com.bank.api.dto.response.TransactionResponse;
import com.bank.tests.account.BaseAccountIT;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("functional")
public class GetTransactionHistoryIT extends BaseAccountIT {

    private final TransactionClient transactionClient = new TransactionClient();

    @Test
    @Tag("smoke")
    @DisplayName("Should return transactions most-recent-first after a deposit and a withdrawal")
    void shouldReturnTransactions_MostRecentFirst() {
        Long accountId = createAccountAndGetId();

        TransactionRequest depositRequest = TransactionDataFactory.validDeposit().build();
        Response depositResponse = transactionClient.deposit(depositRequest, accountId);
        ResponseAssertions.assertStatus(depositResponse, 201);

        TransactionRequest withdrawalRequest = TransactionDataFactory.validWithdrawal().build();
        Response withdrawalResponse = transactionClient.withdraw(withdrawalRequest, accountId);
        ResponseAssertions.assertStatus(withdrawalResponse, 201);

        Response historyResponse = transactionClient.getTransactionHistory(accountId);
        ResponseAssertions.assertStatus(historyResponse, 200);
        ResponseAssertions.assertMatchesSchema(historyResponse, "schemas/transaction-history-response-schema.json");

        List<TransactionResponse> history = Arrays.asList(historyResponse.as(TransactionResponse[].class));
        assertThat(history).hasSize(2);

        TransactionAssertions.assertTransactionResponse(history.get(0), withdrawalRequest, accountId, TransactionType.WITHDRAWAL);
        TransactionAssertions.assertTransactionResponse(history.get(1), depositRequest, accountId, TransactionType.DEPOSIT);
    }

    @Test
    @DisplayName("Should return an empty list for an account with no transactions")
    void shouldReturnEmptyList_WhenAccountHasNoTransactions() {
        Long accountId = createAccountAndGetId();

        Response historyResponse = transactionClient.getTransactionHistory(accountId);
        ResponseAssertions.assertStatus(historyResponse, 200);

        List<TransactionResponse> history = Arrays.asList(historyResponse.as(TransactionResponse[].class));
        assertThat(history).isEmpty();
    }

    @Test
    @DisplayName("Should return 404 when the account does not exist")
    void shouldReturn404_WhenAccountDoesNotExist() {
        Response response = transactionClient.getTransactionHistory(999999L);
        ResponseAssertions.assertStatus(response, 404);

        ErrorResponse errorResponse = response.as(ErrorResponse.class);
        ErrorAssertions.assertNotFound(errorResponse);
    }
}
