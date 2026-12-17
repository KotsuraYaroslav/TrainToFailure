package kotsura.sport_store.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping("/")
    public String home() {
        return "index";
    }

    @GetMapping("/catalog")
    public String catalog() {
        return "catalog";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/user/register")
    public String register() {
        return "register";
    }

    @GetMapping("/account")
    public String account() {
        return "account";
    }

    @GetMapping("/privacy")
    public String privacy() {
        return "privacy";
    }

    @GetMapping("/terms")
    public String terms() {
        return "terms";
    }

    @GetMapping("/accessibility")
    public String accessibility() {
        return "accessibility";
    }

    @GetMapping("/product")
    public String product() {
        return "product";
    }

    @GetMapping("/cart")
    public String cartPage() {
        return "cart";
    }

    @GetMapping("/checkout")
    public String checkout() {
        return "checkout";
    }
}