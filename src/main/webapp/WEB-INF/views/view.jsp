<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html>
<head><meta charset="UTF-8"><title>Loan ${view.loan.id}</title></head>
<body>
  <h1>Loan ${view.loan.id}</h1>
  <table border="1" cellpadding="4">
    <tr><th>Applicant</th><td><c:out value="${view.loan.applicant}"/></td></tr>
    <tr><th>National id</th><td>${view.maskedNationalId}</td></tr>
    <tr><th>Amount</th><td>${view.loan.amount}</td></tr>
    <tr><th>Term (months)</th><td>${view.loan.termMonths}</td></tr>
    <tr><th>Monthly payment</th><td>${view.monthlyPayment}</td></tr>
    <tr><th>Status</th><td>${view.loan.status}</td></tr>
  </table>
  <c:if test="${view.loan.status == 'PENDING'}">
    <form method="post" action="<c:url value='/loans/decision'/>">
      <input type="hidden" name="id" value="${view.loan.id}">
      <button name="action" value="approve">Approve</button>
      <button name="action" value="reject">Reject</button>
    </form>
  </c:if>
  <p><a href="<c:url value='/loans'/>">Back to list</a></p>
</body>
</html>
