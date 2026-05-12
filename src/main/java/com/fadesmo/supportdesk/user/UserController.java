package com.fadesmo.supportdesk.user;

import com.fadesmo.supportdesk.security.CurrentUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    @GetMapping("/me")
    public UserResponse me(@CurrentUser User currentUser) {
        return UserResponse.from(currentUser);
    }
}
