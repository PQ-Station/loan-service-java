package fixtures.loan.controller;

import fixtures.loan.crypto.CryptoService;
import fixtures.loan.db.LoanDao;
import fixtures.loan.service.LoanService;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/** Wires crypto, DAO and service once at startup; servlets fetch the service from the context. */
@WebListener
public class AppBootstrap implements ServletContextListener {
    private static final String SERVICE_ATTR = "loanService";

    @Override
    public void contextInitialized(ServletContextEvent event) {
        LoanService service = new LoanService(new LoanDao(LoanDao.DEFAULT_URL), CryptoService.fromEnv());
        event.getServletContext().setAttribute(SERVICE_ATTR, service);
    }

    static LoanService service(ServletContext context) {
        return (LoanService) context.getAttribute(SERVICE_ATTR);
    }
}
