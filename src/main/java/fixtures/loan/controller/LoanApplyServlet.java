package fixtures.loan.controller;

import java.io.IOException;

import fixtures.loan.model.Loan;
import fixtures.loan.service.LoanService.ValidationException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/loans/apply")
public class LoanApplyServlet extends HttpServlet {
    private static final String FORM_VIEW = "/WEB-INF/views/apply.jsp";

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.getRequestDispatcher(FORM_VIEW).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            Loan loan = AppBootstrap.service(getServletContext()).apply(
                    req.getParameter("applicant"), req.getParameter("nationalId"),
                    req.getParameter("amount"), req.getParameter("termMonths"));
            resp.sendRedirect(req.getContextPath() + "/loans/view?id=" + loan.id());
        } catch (ValidationException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            req.setAttribute("error", e.getMessage());
            req.getRequestDispatcher(FORM_VIEW).forward(req, resp);
        }
    }
}
