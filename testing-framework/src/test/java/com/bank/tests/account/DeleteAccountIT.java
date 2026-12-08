package com.bank.tests.account;

import com.bank.api.assertions.ErrorAssertions;
import com.bank.api.assertions.ResponseAssertions;
import com.bank.api.client.AccountClient;
import com.bank.api.client.TransactionClient;
import com.bank.api.data.AccountDataFactory;
import com.bank.api.data.TransactionDataFactory;
import com.bank.api.dto.response.AccountResponse;
import com.bank.api.dto.response.ErrorResponse;
import com.bank.api.dto.response.TransactionResponse;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;


@Tag("functional")
public class DeleteAccountIT {

    private final AccountClient accountClient = new AccountClient();


    @Test
    @Tag("smoke")
    @DisplayName("Should delete account successfully")
    void shouldDeleteAccount_WhenAccountExists() {
        Response response = accountClient.createAccount(AccountDataFactory.validCreateAccount().build());
        ResponseAssertions.assertStatus(response, 201);
        Long accountId = response.as(AccountResponse.class).id();

        Response deleteResponse = accountClient.deleteAccountById(accountId);
        ResponseAssertions.assertStatus(deleteResponse, 204);

        Response getResponse = accountClient.getAccountById(accountId);
        ResponseAssertions.assertStatus(getResponse, 404);
    }

    @Test
    @DisplayName("Deleting an account with history returns 409 and preserves the posted transaction")
    void shouldPreserveAccountAndHistory_WhenDeletionConflicts() {
        Response created = accountClient.createAccount(AccountDataFactory.validCreateAccount().build());
        ResponseAssertions.assertStatus(created, 201);
        AccountResponse account = created.as(AccountResponse.class);
        TransactionClient transactions = new TransactionClient();
        var deposit = TransactionDataFactory.validDeposit().build();
        Response posted = transactions.deposit(deposit, account.id());
        ResponseAssertions.assertStatus(posted, 201);

        Response deleted = accountClient.deleteAccountById(account.id());
        ResponseAssertions.assertJsonResponse(deleted, 409);
        ResponseAssertions.assertMatchesSchema(deleted, "schemas/error-response-schema.json");
        assertThat(deleted.as(ErrorResponse.class).message()).contains("transaction history");

        Response retained = accountClient.getAccountById(account.id());
        ResponseAssertions.assertStatus(retained, 200);
        assertThat(retained.as(AccountResponse.class).money().amount())
                .isEqualByComparingTo(account.money().amount().add(deposit.amount()));
        Response history = transactions.getTransactionHistory(account.id());
        ResponseAssertions.assertStatus(history, 200);
        assertThat(history.as(TransactionResponse[].class)).extracting(TransactionResponse::id)
                .containsExactly(posted.as(TransactionResponse.class).id());
    }

    @Test
    @DisplayName("Should return 404 when attempting to delete non-existing account")
    void shouldReturn404_WhenDeletingNonExistingAccount() {
        Response response = accountClient.deleteAccountById(999999L);
        ResponseAssertions.assertStatus(response, 404);

        ErrorResponse errorResponse = response.as(ErrorResponse.class);
        ErrorAssertions.assertNotFound(errorResponse);
    }

    @Test
    @DisplayName("Should return 400 when attempting to delete account with non-numeric ID")
    void shouldReturn400_WhenDeletingNonNumericId() {
        Response response = accountClient.deleteAccountById("asd");
        ResponseAssertions.assertStatus(response, 400);

        ErrorResponse errorResponse = response.as(ErrorResponse.class);
        ErrorAssertions.assertInvalidPathParameter(errorResponse);
    }
}
