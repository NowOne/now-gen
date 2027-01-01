package com.nowone.web.chat;

import com.nowone.chat.cmm.Chat.Actor;
import com.nowone.chat.service.ChatException;
import com.nowone.chat.service.ChatIdentity;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.function.Supplier;

public class ChatSession implements ChatIdentity {
    private final HttpServletRequest httpServletRequest;
    private final EmployeeDirectory employeeDirectory;

    ChatSession(HttpServletRequest httpServletRequest, EmployeeDirectory employeeDirectory) {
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
        return peers(actor).contains(peer);
    }

    List<String> peers(Actor actor) {
        return employeeDirectory.companies().get(actor.company()).stream()
                .filter(u -> !u.equals(actor.user()))
                .toList();
    }

    <T> T inCompany(Supplier<T> action) {
        Actor actor = current();
        CmRequestContext ctx = new CmRequestContext(
                httpServletRequest.getRequestId(),
                httpServletRequest.getSession().getId(),
                actor.company(),
                actor.company());
        return ScopedValue.where(CmScopedHelper.CTX, ctx).call(action::get);
    }
}
