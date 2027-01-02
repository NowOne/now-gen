package com.nowone.web.chat;

import com.nowone.chat.cmm.Chat.Actor;
import com.nowone.chat.service.ChatException;
import com.nowone.chat.service.ChatIdentity;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

public class ChatSession implements ChatIdentity {
    private final HttpServletRequest httpServletRequest;
    private final EmployeeDirectory employeeDirectory;

    private final String retentionAdmin;
    private final EmployeeLookup lookup;

    ChatSession(
            HttpServletRequest httpServletRequest,
            EmployeeDirectory employeeDirectory,
            org.springframework.beans.factory.ObjectProvider<EmployeeLookup> employeeLookup,
            @org.springframework.beans.factory.annotation.Value("${now.chat.retention-admin:}") String retentionAdmin) {
        this.retentionAdmin = retentionAdmin;
        this.lookup = employeeLookup.getIfAvailable();
        this.httpServletRequest = httpServletRequest;
        this.employeeDirectory = employeeDirectory;
    }

    @Override
    public Actor current() {
        String user = httpServletRequest.getRemoteUser();
        if (user == null || httpServletRequest.getSession(false) == null)
            throw new ChatException(ChatException.Code.DENIED);
        Actor actor = resolve(httpServletRequest.getSession(false), user);
        if (!"/api/home".equals(httpServletRequest.getServletPath())
                && !actor.company().equals(httpServletRequest.getHeader("X-Chat-Company")))
            throw new ChatException(ChatException.Code.DENIED);
        if (CmScopedHelper.ctx() != null
                && !actor.company().equals(CmScopedHelper.ctx().getSchemaId()))
            throw new ChatException(ChatException.Code.DENIED);
        return actor;
    }

    Actor identify(HttpSession http) {
        SecurityContext security =
                (SecurityContext) http.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        if (!security.getAuthentication().isAuthenticated()) throw new IllegalStateException();
        return resolve(http, security.getAuthentication().getName());
    }

    Actor resolve(jakarta.servlet.http.HttpSession session, String user) {
        List<String> allowed = employeeDirectory.companiesOf(user);
        if (allowed.isEmpty()) throw new ChatException(ChatException.Code.DENIED);
        String selected = (String) session.getAttribute("chat.company");
        if (selected != null && !allowed.contains(selected)) throw new ChatException(ChatException.Code.DENIED);
        return new Actor(selected == null ? allowed.getFirst() : selected, user);
    }

    List<String> companies(Actor actor) {
        return employeeDirectory.companiesOf(actor.user());
    }

    Actor select(String company) {
        Actor actor = current();
        if (company == null || !companies(actor).contains(company)) throw new ChatException(ChatException.Code.DENIED);
        httpServletRequest.getSession(false).setAttribute("chat.company", company);
        return new Actor(company, actor.user());
    }

    @Override
    public boolean canChatWith(Actor actor, String peer) {
        if (actor.user().equals(peer)
                || !employeeDirectory.companies().get(actor.company()).contains(peer)) return false;
        return lookup == null
                || lookup.find(actor.company(), actor.user(), "", peer).stream().anyMatch(p -> peer.equals(p.id()));
    }

    List<String> peers(Actor actor) {
        return lookup == null
                ? employeeDirectory.companies().get(actor.company()).stream()
                        .filter(u -> !u.equals(actor.user()))
                        .limit(20)
                        .toList()
                : List.of();
    }

    EmployeeLookup.Result employees(String query, String department, int offset) {
        Actor actor = current();
        if (query.length() > 100 || offset < 0) throw new ChatException(ChatException.Code.INVALID);
        java.util.Set<String> allowed =
                new java.util.HashSet<>(employeeDirectory.companies().get(actor.company()));
        allowed.remove(actor.user());
        String term = query.strip().toLowerCase(java.util.Locale.ROOT);
        List<EmployeeLookup.Person> matches = lookup == null
                ? allowed.stream()
                        .sorted()
                        .filter(id -> id.toLowerCase(java.util.Locale.ROOT).contains(term))
                        .map(id -> new EmployeeLookup.Person(id, id, id, ""))
                        .toList()
                : lookup.find(actor.company(), actor.user(), term, null).stream()
                        .filter(p -> allowed.contains(p.id()))
                        .toList();
        List<EmployeeLookup.Person> page = matches.stream()
                .filter(p -> department.isEmpty() || department.equals(p.department()))
                .skip(offset)
                .limit(21)
                .toList();
        return new EmployeeLookup.Result(
                page.stream().limit(20).toList(),
                matches.stream()
                        .map(EmployeeLookup.Person::department)
                        .filter(d -> !d.isBlank())
                        .distinct()
                        .sorted()
                        .toList(),
                page.size() > 20);
    }

    public <T> T inCompany(Supplier<T> action) {
        Actor actor = current();
        CmRequestContext ctx = new CmRequestContext(
                httpServletRequest.getRequestId(),
                httpServletRequest.getSession().getId(),
                actor.company(),
                actor.company());
        return ScopedValue.where(CmScopedHelper.CTX, ctx).call(action::get);
    }

    @Override
    public boolean retentionAdmin(Actor actor) {
        return httpServletRequest.isUserInRole("EDITOR")
                && java.util.Arrays.stream(retentionAdmin.split(","))
                        .map(String::strip)
                        .anyMatch(s -> s.equals(actor.company() + "/" + actor.user()));
    }
}
