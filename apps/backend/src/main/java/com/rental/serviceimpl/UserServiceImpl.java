// package com.rental.serviceimpl;

// import java.time.LocalDateTime;
// import java.util.HashSet;
// import java.util.Set;
// import java.util.UUID;

// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.beans.factory.annotation.Value;
// import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
// import org.springframework.stereotype.Service;

// import com.rental.entity.Role;
// import com.rental.entity.User;
// import com.rental.entity.VerificationToken;
// import com.rental.repository.UserRepository;
// import com.rental.repository.VerificationTokenRepository;
// import com.rental.service.EmailService;
// import com.rental.service.JwtService;

// @Service
// public class UserServiceImpl {

//   @Autowired
//   private UserRepository userRepo;

//   @Autowired
//   private VerificationTokenRepository tokenRepo;

//   @Autowired
//   private EmailService emailService;

//   @Autowired
//   private JwtService jwtService;
  
//   @Value("${admin.email.domain}")
//   private String adminemail;
  

//   public String signup(String name, String email, String password) {
//     if (userRepo.findByEmail(email).isPresent()) {
//       throw new RuntimeException("Email already exists");
//     }

//     User user = new User();
//     user.setName(name);
//     user.setEmail(email);
//     user.setPassword(new BCryptPasswordEncoder().encode(password));
//     user.setVerified(false);

//     Set<Role> roles = new HashSet<>();
//     roles.add(Role.USER);
    
//     if (email.contains(adminemail)) {
//       roles.add(Role.ADMIN);
//     }
    
        
//     user.setRoles(roles);

//     userRepo.save(user);

//     String token = UUID.randomUUID().toString();
//     VerificationToken vt = new VerificationToken();
//     vt.setToken(token);
//     vt.setUser(user);
//     vt.setExpiryDate(LocalDateTime.now().plusHours(1));
//     tokenRepo.save(vt);

//     emailService.sendVerificationEmail(email, token);
//     return "Verification mail sent";
//   }

//   public String verifyEmail(String token) {
//     VerificationToken vt = tokenRepo.findByToken(token).orElseThrow(() -> new RuntimeException("Invalid token"));
//     if (vt.getExpiryDate().isBefore(LocalDateTime.now())) {
//       throw new RuntimeException("Token expired");
//     }

//     User user = vt.getUser();
//     user.setVerified(true);
//     userRepo.save(user);
//     return "Email verified";
//   }

//   public String login(String email, String password) {
//     User user = userRepo.findByEmail(email).orElseThrow(() -> new RuntimeException("Invalid email"));
//     if (!user.isVerified()) {
//       throw new RuntimeException("Email not verified");
//     }
//     if (!new BCryptPasswordEncoder().matches(password, user.getPassword())) {
//       throw new RuntimeException("Invalid password");
//     }

//     return jwtService.generateToken(user);
//   }
// }


package com.rental.serviceimpl;
 
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
 
import com.rental.entity.Role;
import com.rental.entity.User;
import com.rental.entity.VerificationToken;
import com.rental.repository.UserRepository;
import com.rental.repository.VerificationTokenRepository;
import com.rental.service.EmailService;
import com.rental.service.JwtService;
 
@Service
public class UserServiceImpl {
 
  @Autowired
  private UserRepository userRepo;
 
  @Autowired
  private VerificationTokenRepository tokenRepo;
 
  @Autowired
  private EmailService emailService;
 
  @Autowired
  private JwtService jwtService;
  @Value("${admin.email.domain}")
  private String adminemail;

 
  public String signup(String name, String email, String password) {
    if (userRepo.findByEmail(email).isPresent()) {
      throw new RuntimeException("Email already exists");
    }
 
    User user = new User();
    user.setName(name);
    user.setEmail(email);
    user.setPassword(new BCryptPasswordEncoder().encode(password));
    user.setVerified(false);
 
    Set<Role> roles = new HashSet<>();
    roles.add(Role.USER);
    if (email.contains(adminemail)) {
      roles.add(Role.ADMIN);
    }

    user.setRoles(roles);
 
    userRepo.save(user);
 
    String token = UUID.randomUUID().toString();
    VerificationToken vt = new VerificationToken();
    vt.setToken(token);
    vt.setUser(user);
    vt.setExpiryDate(LocalDateTime.now().plusHours(1));
    tokenRepo.save(vt);
 
    emailService.sendVerificationEmail(email, token);
    return "Verification mail sent";
  }
 
  
  public String verifyEmail(String token) {
	    VerificationToken vt = tokenRepo.findByToken(token)
	        .orElseThrow(() -> new RuntimeException("Invalid token"));
 
	    if (vt.getExpiryDate().isBefore(LocalDateTime.now())) {
	        throw new RuntimeException("Token expired");
	    }
 
	    User user = vt.getUser();
	    user.setVerified(true);
	    userRepo.save(user);
 
	    return jwtService.generateToken(user);
	}
 
 
  public String login(String email, String password) {
    User user = userRepo.findByEmail(email).orElseThrow(() -> new RuntimeException("Invalid email"));
    if (!user.isVerified()) {
      throw new RuntimeException("Email not verified");
    }
    if (!new BCryptPasswordEncoder().matches(password, user.getPassword())) {
      throw new RuntimeException("Invalid password");
    }
 
    return jwtService.generateToken(user);
  }
}