package fixtures.loan.controller;

import java.io.IOException;

import fixtures.loan.service.LoanService.NotFoundException;
import fixtures.loan.service.LoanService.ValidationException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** No login or CSRF token: a real service must put both in front of this. */
@WebServlet("/loans/decision")
public class LoanDecisionServlet extends HttpServlet {
    private static final String APPROVE = "approve";
    private static final String REJECT = "reject";

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String action = req.getParameter("action");
        if (!APPROVE.equals(action) && !REJECT.equals(action)) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "action must be approve or reject");
            return;
        }
        try {
            long id = Long.parseLong(req.getParameter("id"));
            AppBootstrap.service(getServletContext()).decide(id, APPROVE.equals(action));
            resp.sendRedirect(req.getContextPath() + "/loans/view?id=" + id);
        } catch (NumberFormatException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "id must be a number");
        } catch (NotFoundException e) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, e.getMessage());
        } catch (ValidationException e) {
            resp.sendError(HttpServletResponse.SC_CONFLICT, e.getMessage());
        }
    }
}
