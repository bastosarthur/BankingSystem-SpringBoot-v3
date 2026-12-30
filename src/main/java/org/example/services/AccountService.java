package org.example.services;

import jakarta.annotation.PostConstruct;
import org.example.config.security.JwtService;
import org.example.dto.requests.CreateAccountRequest;
import org.example.dto.requests.LoginRequest;
import org.example.dto.responses.AccountCreationResponse;
import org.example.dto.responses.BalanceResponse;
import org.example.dto.responses.LoginResponse;
import org.example.entities.Account;
import org.example.entities.AccountCredentials;
import org.example.enums.AccountStatus;
import org.example.enums.Role;
import org.example.exceptions.*;
import org.example.repositories.AccountCredentialsRepository;
import org.example.repositories.AccountRepository;
import org.example.utility.AccountValidator;
import org.example.utility.CardNumberGenerator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class
AccountService {

    private final AccountRepository accountRep;
    private final AccountCredentialsRepository credentialsRep;
    private final AccountValidator accValidator;
    private final CardNumberGenerator cardGenerator;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AccountService(
            AccountRepository accountRep, AccountCredentialsRepository credentialsRep,
            AccountValidator accValidator, CardNumberGenerator cardGenerator,
            PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.accountRep = accountRep;
        this.credentialsRep = credentialsRep;
        this.accValidator = accValidator;
        this.cardGenerator = cardGenerator;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;


    }

    @PostConstruct
    public void initialize() {
        System.out.println("AccountService initialized successfully");
    }

    @Transactional
    public AccountCreationResponse createAccount(CreateAccountRequest request) {
        accValidator.validate(request); // AccountValidator helper

        Account account = new Account(request); // Instantiating Account via focused constructor
        String cardNumber = cardGenerator.generateUniqueCardNumber(); // CardNumberGenerator helper
        account.setCardNumber(cardNumber); // Setting generated cardNumber to account

        String hashedPassword = passwordEncoder.encode(request.password());
        accountRep.save(account);

        Role role = switch(request.type()) {
            case PERSON -> Role.USER;
            case BUSINESS -> Role.BUSINESS;
            default -> throw new UnauthorizedAccessException();
        };
        AccountCredentials credentials = new AccountCredentials(
                account.getAccountNumber(), hashedPassword, role);

        credentialsRep.save(credentials); // accountNumber and hashedPassword persisted in a different table

        return new AccountCreationResponse(account); // Returning record type response DTO
    }

    @Transactional(readOnly = true)
    public LoginResponse accountLogin(LoginRequest request) {

        Account account = accountRep.findByCpfOrCnpj(request.document())
                .orElseThrow(InvalidCredentialsException::new);
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new InvalidAccountStatusException(ErrorMessages.ACCOUNT_CLOSED);
        }
        AccountCredentials credentials = credentialsRep.findById(account.getAccountNumber())
                .orElseThrow(InvalidCredentialsException::new);
        String hashedPassword = credentials.getHashedPassword();
        if (!passwordEncoder.matches(request.password(), hashedPassword)) {
            throw new InvalidCredentialsException();
        }
        String token = jwtService.generateToken(String.valueOf(account.getAccountNumber()), credentials.getRole());
        return new LoginResponse(account, token);
    }

    @Transactional(readOnly = true)
    public BalanceResponse accountBalance(Long accountNumber) {

        BalanceResponse response = accountRep.accountBalance(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found."));

        return response;
    }

}
