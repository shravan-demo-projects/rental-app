// package com.rental.controller;

// import java.util.Map;

// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.http.ResponseEntity;
// import org.springframework.web.bind.annotation.GetMapping;
// import org.springframework.web.bind.annotation.PostMapping;
// import org.springframework.web.bind.annotation.RequestBody;
// import org.springframework.web.bind.annotation.RequestMapping;
// import org.springframework.web.bind.annotation.RequestParam;
// import org.springframework.web.bind.annotation.RestController;

// import com.rental.serviceimpl.UserServiceImpl;

// import jakarta.validation.Valid;

// @RestController
// @RequestMapping("/auth")
// public class AuthController {
//   @Autowired
//   UserServiceImpl userService;

//   @PostMapping("/signup")
//   public ResponseEntity<String> signup(@Valid @RequestBody Map<String, String> req) {
//     return ResponseEntity.ok(userService.signup(req.get("name"), req.get("email"), req.get("password")));
//   }

//   @GetMapping("/verify")
//   public ResponseEntity<String> verify(@RequestParam String token) {
//     return ResponseEntity.ok(userService.verifyEmail(token));
//   }

//   @PostMapping("/signin")
//   public ResponseEntity<String> login(@Valid @RequestBody Map<String, String> req) {
//     return ResponseEntity.ok(userService.login(req.get("email"), req.get("password")));
//   }
// }


package com.rental.controller;
 
import java.util.Map;
 
 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
 
import com.rental.serviceimpl.UserServiceImpl;
 
import jakarta.validation.Valid;
 
@RestController
@RequestMapping("/auth")
public class AuthController {
  @Autowired
  UserServiceImpl userService;
 
  @PostMapping("/signup")
  public ResponseEntity<String> signup(@Valid @RequestBody Map<String, String> req) {
    return ResponseEntity.ok(userService.signup(req.get("name"), req.get("email"), req.get("password")));
  }
 
  // @GetMapping("/verify")
  // public ResponseEntity<String> verify(@RequestParam String token) {
	//   String jwtToken = userService.verifyEmail(token);
	//   return ResponseEntity.ok(jwtToken);
  // }
 
 @GetMapping("/verify")
public void verify(@RequestParam String token, HttpServletResponse response) throws IOException {
    String jwtToken = userService.verifyEmail(token);
    String redirectUrl = "http://localhost:3000/verify-success?token=" + jwtToken;
    response.sendRedirect(redirectUrl);
}

  @PostMapping("/signin")
  public ResponseEntity<String> login(@Valid @RequestBody Map<String, String> req) {
    return ResponseEntity.ok(userService.login(req.get("email"), req.get("password")));
  }
  
}