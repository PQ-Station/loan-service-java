package fixtures.loan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fixtures.loan.crypto.CryptoService;
import fixtures.loan.db.LoanDao;
import fixtures.loan.model.Loan;
import fixtures.loan.model.LoanStatus;
import fixtures.loan.service.LoanService;
import fixtures.loan.service.LoanService.IntegrityException;
import fixtures.loan.service.LoanService.ValidationException;

class LoanServiceTest {
    private static final String NATIONAL_ID = "123456789";

    private LoanDao dao;
    private CryptoService crypto;
    private LoanService service;

    @BeforeEach
    void setUp() {
        dao = new LoanDao("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        crypto = new CryptoService(new byte[32]);
        service = new LoanService(dao, crypto);
    }

    @Test
    void should_store_national_id_as_ciphertext_when_loan_applied() {
        Loan loan = service.apply("Asha", NATIONAL_ID, "5000.00", "24");

        assertFalse(loan.nationalIdEnc().contains(NATIONAL_ID));
        assertEquals(NATIONAL_ID, crypto.decrypt(loan.nationalIdEnc()));
    }

    @Test
    void should_mask_all_but_last_four_digits_when_viewing_loan() {
        Loan loan = service.apply("Asha", NATIONAL_ID, "5000.00", "24");

        assertEquals("*****6789", service.get(loan.id()).maskedNationalId());
    }

    @Test
    void should_return_amortised_payment_when_viewing_loan() {
        Loan loan = service.apply("Asha", NATIONAL_ID, "10000.00", "12");

        assertEquals(new BigDecimal("867.57"), service.get(loan.id()).monthlyPayment());
    }

    @Test
    void should_reject_application_when_amount_has_more_than_two_decimals() {
        assertThrows(ValidationException.class, () -> service.apply("Asha", NATIONAL_ID, "10.001", "24"));
    }

    @Test
    void should_reject_application_when_term_out_of_range() {
        assertThrows(ValidationException.class, () -> service.apply("Asha", NATIONAL_ID, "1000", "5"));
    }

    @Test
    void should_reject_application_when_national_id_not_nine_digits() {
        assertThrows(ValidationException.class, () -> service.apply("Asha", "12345", "1000", "24"));
    }

    @Test
    void should_mark_loan_approved_when_decided_while_pending() {
        Loan loan = service.apply("Asha", NATIONAL_ID, "5000.00", "24");

        service.decide(loan.id(), true);

        assertEquals(LoanStatus.APPROVED, service.get(loan.id()).loan().status());
    }

    @Test
    void should_reject_second_decision_when_loan_not_pending() {
        Loan loan = service.apply("Asha", NATIONAL_ID, "5000.00", "24");
        service.decide(loan.id(), true);

        assertThrows(ValidationException.class, () -> service.decide(loan.id(), false));
    }

    @Test
    void should_fail_integrity_check_when_tag_does_not_match_row() {
        Loan loan = service.apply("Asha", NATIONAL_ID, "5000.00", "24");
        dao.decide(loan.id(), LoanStatus.APPROVED, loan.tag());

        assertThrows(IntegrityException.class, () -> service.get(loan.id()));
    }

    @Test
    void should_produce_different_ciphertext_when_same_plaintext_encrypted_twice() {
        assertNotEquals(crypto.encrypt("same"), crypto.encrypt("same"));
    }

    @Test
    void should_throw_when_ciphertext_tampered() {
        String enc = crypto.encrypt("secret");
        char flipped = enc.charAt(enc.length() - 6) == 'A' ? 'B' : 'A';
        String broken = enc.substring(0, enc.length() - 6) + flipped + enc.substring(enc.length() - 5);

        assertThrows(IllegalStateException.class, () -> crypto.decrypt(broken));
    }

    @Test
    void should_verify_signature_only_for_original_payload() {
        String tag = crypto.sign("payload");

        assertTrue(crypto.verify("payload", tag));
        assertFalse(crypto.verify("payload2", tag));
    }
}
