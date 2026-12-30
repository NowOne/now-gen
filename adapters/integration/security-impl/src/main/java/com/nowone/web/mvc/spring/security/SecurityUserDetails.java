package com.nowone.web.mvc.spring.security;

import com.nowone.cm.dto.CmUserInfo;
import java.util.Collection;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

public class SecurityUserDetails extends User {

    private static final long serialVersionUID = 1L;

    private CmUserInfo userInfo;

    public SecurityUserDetails(
            CmUserInfo userInfo, String password, Collection<? extends GrantedAuthority> authorities) {
        this(userInfo.getUserId(), password, true, true, true, true, authorities);

        this.userInfo = userInfo;
    }

    public SecurityUserDetails(String username, String password, Collection<? extends GrantedAuthority> authorities) {
        this(username, password, true, true, true, true, authorities);
    }

    public SecurityUserDetails(
            String username,
            String password,
            boolean enabled,
            boolean accountNonExpired,
            boolean credentialsNonExpired,
            boolean accountNonLocked,
            Collection<? extends GrantedAuthority> authorities) {
        super(username, password, enabled, accountNonExpired, credentialsNonExpired, accountNonLocked, authorities);
    }

    public String getUserId() {
        return this.getUsername();
    }

    public CmUserInfo getUserInfo() {
        return this.userInfo;
    }
}
