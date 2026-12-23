package fixtures.loan.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;
import java.util.regex.Pattern;

import fixtures.loan.crypto.CryptoService;
import fixtures.loan.db.LoanDao;
import fixtures.loan.model.Loan;
import fixtures.loan.model.LoanStatus;
import fixtures.loan.model.LoanView;

public final class LoanService {
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000");
    public static final int MIN_TERM_MONTHS = 6;
    public static final int MAX_TERM_MONTHS = 360;

    /** Flat toy rate; a real service would price by risk. */
    private static final BigDecimal ANNUAL_RATE = new BigDecimal("0.075");
    private static final int MONTHS_PER_YEAR = 12;
    private static final int MAX_NAME_LENGTH = 100;
    private static final int VISIBLE_ID_DIGITS = 4;
    private static final Pattern NATIONAL_ID = Pattern.compile("\\d{9}");
    private static final MathContext MC = MathContext.DECIMAL64;

    private final LoanDao dao;
    private final CryptoService crypto;

    public LoanService(LoanDao dao, CryptoService crypto) {
        this.dao = dao;
        this.crypto = crypto;
    }

    /** Validates raw form input, encrypts the national id, signs the row and stores it as PENDING. */
    public Loan apply(String applicant, String nationalId, String amountText, String termText) {
        String name = applicant == null ? "" : applicant.trim();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("Name is required (max " + MAX_NAME_LENGTH + " characters).");
        }
        if (nationalId == null || !NATIONAL_ID.matcher(nationalId.trim()).matches()) {
            throw new ValidationException("National id must be 9 digits.");
        }
        BigDecimal amount = parseAmount(amountText);
        int term = parseTerm(termText);

        Loan draft = new Loan(0, name, crypto.encrypt(nationalId.trim()), amount, term, LoanStatus.PENDING, "");
        return dao.insert(draft.withStatus(LoanStatus.PENDING, crypto.sign(draft.signedPayload())));
    }

    public List<Loan> list() {
        List<Loan> loans = dao.findAll();
        loans.forEach(this::verify);
        return loans;
    }

    public LoanView get(long id) {
        Loan loan = verify(dao.find(id).orElseThrow(() -> new NotFoundException("Loan " + id + " not found.")));
        return new LoanView(loan, mask(crypto.decrypt(loan.nationalIdEnc())), monthlyPayment(loan));
    }

    public void decide(long id, boolean approve) {
        Loan loan = verify(dao.find(id).orElseThrow(() -> new NotFoundException("Loan " + id + " not found.")));
        LoanStatus next = approve ? LoanStatus.APPROVED : LoanStatus.REJECTED;
        String tag = crypto.sign(loan.withStatus(next, "").signedPayload());
        if (!dao.decide(id, next, tag)) {
            throw new ValidationException("Loan " + id + " is not pending.");
        }
    }

    /** Standard amortisation: P*r*(1+r)^n / ((1+r)^n - 1), r = monthly rate. */
    static BigDecimal monthlyPayment(Loan loan) {
        BigDecimal r = ANNUAL_RATE.divide(BigDecimal.valueOf(MONTHS_PER_YEAR), MC);
        BigDecimal growth = BigDecimal.ONE.add(r).pow(loan.termMonths(), MC);
        return loan.amount().multiply(r).multiply(growth)
                .divide(growth.subtract(BigDecimal.ONE), MC)
                .setScale(2, RoundingMode.HALF_UP);
    }

    static String mask(String nationalId) {
        int hidden = Math.max(0, nationalId.length() - VISIBLE_ID_DIGITS);
        return "*".repeat(hidden) + nationalId.substring(hidden);
    }

    private Loan verify(Loan loan) {
        if (!crypto.verify(loan.signedPayload(), loan.tag())) {
            throw new IntegrityException("Loan " + loan.id() + " failed its integrity check.");
        }
        return loan;
    }

    private static BigDecimal parseAmount(String text) {
        BigDecimal amount;
        try {
            amount = new BigDecimal(text == null ? "" : text.trim()).setScale(2, RoundingMode.UNNECESSARY);
        } catch (NumberFormatException | ArithmeticException e) {
            throw new ValidationException("Amount must be a number with at most 2 decimals.");
        }
        if (amount.signum() <= 0 || amount.compareTo(MAX_AMOUNT) > 0) {
            throw new ValidationException("Amount must be above 0 and at most " + MAX_AMOUNT.toPlainString() + ".");
        }
        return amount;
    }

    private static int parseTerm(String text) {
        int term;
        try {
            term = Integer.parseInt(text == null ? "" : text.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Term must be a whole number of months.");
        }
        if (term < MIN_TERM_MONTHS || term > MAX_TERM_MONTHS) {
            throw new ValidationException("Term must be " + MIN_TERM_MONTHS + " to " + MAX_TERM_MONTHS + " months.");
        }
        return term;
    }

    public static class ValidationException extends RuntimeException {
        public ValidationException(String message) { super(message); }
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) { super(message); }
    }

    public static class IntegrityException extends RuntimeException {
        public IntegrityException(String message) { super(message); }
    }
}
