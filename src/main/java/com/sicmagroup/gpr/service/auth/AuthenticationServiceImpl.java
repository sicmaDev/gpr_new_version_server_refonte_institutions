package com.sicmagroup.gpr.service.auth;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sicmagroup.gpr.api.auth.AuthenticationRequest;
import com.sicmagroup.gpr.api.auth.AuthenticationResponse;
import com.sicmagroup.gpr.api.auth.UpdatePwdRequest;
import com.sicmagroup.gpr.api.auth.ThemeRequest;
import com.sicmagroup.gpr.api.auth.UpdateRequest;
import com.sicmagroup.gpr.api.config.setting.AppearanceRequest;
import com.sicmagroup.gpr.api.config.setting.BotRequest;
import com.sicmagroup.gpr.api.config.setting.InstitutionRequest;
import com.sicmagroup.gpr.api.config.setting.MailRequest;
import com.sicmagroup.gpr.api.config.setting.SmsRequest;
import com.sicmagroup.gpr.api.config.user.AddEmailReceiver;
import com.sicmagroup.gpr.api.config.user.ForgetPasswordRequest;
import com.sicmagroup.gpr.utils.PasswordGenerator;
import com.sicmagroup.gpr.utils.AccountMails;
import com.sicmagroup.gpr.api.config.user.RegisterRequest;
import com.sicmagroup.gpr.domain.dto.AlertDto;
import com.sicmagroup.gpr.domain.dto.ApiResponseDto;
import com.sicmagroup.gpr.domain.dto.CategorieObjetDto;
import com.sicmagroup.gpr.domain.dto.ClaimDto;
import com.sicmagroup.gpr.domain.dto.CollectionChannelDto;
import com.sicmagroup.gpr.domain.dto.ErrorResponse;
import com.sicmagroup.gpr.domain.dto.ExistingSolutionDto;
import com.sicmagroup.gpr.domain.dto.ExistingSolutionResponse;
import com.sicmagroup.gpr.domain.dto.ExternalRecourseDto;
import com.sicmagroup.gpr.domain.dto.LanguageDto;
import com.sicmagroup.gpr.domain.dto.ObjetDto;
import com.sicmagroup.gpr.domain.dto.PosteDto;
import com.sicmagroup.gpr.domain.dto.ProductDto;
import com.sicmagroup.gpr.domain.dto.ServicePointDto;
import com.sicmagroup.gpr.domain.dto.SuggestionDto;
import com.sicmagroup.gpr.domain.dto.UserDto;
import com.sicmagroup.gpr.domain.dto.claimResponse.ObjetResponse;
import com.sicmagroup.gpr.domain.dto.claimResponse.PosteResponse;
import com.sicmagroup.gpr.domain.dto.claimResponse.ServicePointResponse;
import com.sicmagroup.gpr.domain.enumeration.ClaimStatus;
import com.sicmagroup.gpr.domain.enumeration.ClaimType;
import com.sicmagroup.gpr.domain.enumeration.ConfigExportEnum;
import com.sicmagroup.gpr.domain.enumeration.Habilitation;
import com.sicmagroup.gpr.domain.enumeration.LogTarget;
import com.sicmagroup.gpr.domain.enumeration.LogType;
import com.sicmagroup.gpr.domain.enumeration.Role;
import com.sicmagroup.gpr.domain.enumeration.SatisfactionStatus;
import com.sicmagroup.gpr.domain.enumeration.ServicePointEnum;
import com.sicmagroup.gpr.domain.model.CategorieObjet;
import com.sicmagroup.gpr.domain.model.Claim;
import com.sicmagroup.gpr.domain.model.CollectionChannel;
import com.sicmagroup.gpr.domain.model.ExistingSolution;
import com.sicmagroup.gpr.domain.model.ExternalRecourse;
import com.sicmagroup.gpr.domain.model.Language;
import com.sicmagroup.gpr.domain.model.Log;
import com.sicmagroup.gpr.domain.model.Objet;
import com.sicmagroup.gpr.domain.model.Poste;
import com.sicmagroup.gpr.domain.model.Product;
import com.sicmagroup.gpr.domain.model.ServicePoint;
import com.sicmagroup.gpr.domain.model.Setting;
import com.sicmagroup.gpr.domain.model.Solution;
import com.sicmagroup.gpr.domain.model.Suggestion;
import com.sicmagroup.gpr.domain.model.User;
import com.sicmagroup.gpr.repository.CategorieObjetRepository;
import com.sicmagroup.gpr.repository.ClaimRepository;
import com.sicmagroup.gpr.repository.CollectionChannelRespository;
import com.sicmagroup.gpr.repository.ExistingSolutionRepository;
import com.sicmagroup.gpr.repository.ExternalRecourseRepository;
import com.sicmagroup.gpr.repository.LanguageRepository;
import com.sicmagroup.gpr.repository.ObjetRepository;
import com.sicmagroup.gpr.repository.PosteRepository;
import com.sicmagroup.gpr.repository.ProductRepository;
import com.sicmagroup.gpr.repository.ServicePointRepository;
import com.sicmagroup.gpr.repository.SuggestionRepository;
import com.sicmagroup.gpr.repository.UserRepository;
import com.sicmagroup.gpr.sla.service.SlaAlertService;
import com.sicmagroup.gpr.sla.service.SlaConfig;
import com.sicmagroup.gpr.service.MailService;
import com.sicmagroup.gpr.service.claim.ClaimService;
import com.sicmagroup.gpr.service.faq.FaqServiceImpl;
import com.sicmagroup.gpr.service.jwt.JwtServiceImpl;
import com.sicmagroup.gpr.service.log.LogServiceImpl;
import com.sicmagroup.gpr.service.setting.SettingServiceImpl;
import com.sicmagroup.gpr.utils.Constante;
import com.sicmagroup.gpr.utils.SettingSecrets;
import com.sicmagroup.gpr.utils.Utils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthenticationServiceImpl implements AuthenticationService {
    private final com.sicmagroup.gpr.sla.service.EcheanceObjet echeanceObjet;

    private final UserRepository userRepository;
    private final SlaConfig slaConfig;
    private final SlaAlertService slaAlertService;
    private final PasswordEncoder passwordEncoder;
    private final JwtServiceImpl jwtServiceImpl;
    private final AuthenticationManager authenticationManager;
    private final ModelMapper modelMapper;
    private final PosteRepository posteRepository;
    private final ServicePointRepository servicePointRepository;
    private final ProductRepository productRepository;
    private final ObjetRepository objetRepository;
    private final LanguageRepository languageRepository;
    private final CollectionChannelRespository collectionChannelRespository;
    private final ExternalRecourseRepository externalRecourseRepository;
    private final ClaimRepository claimRepository;
    private final SuggestionRepository suggestionRepository;
    private final FaqServiceImpl faqServiceImpl;
    private final ExistingSolutionRepository existingSolutionRepository;
    private final CategorieObjetRepository categorieObjetRepository;
    private final SettingServiceImpl settingServiceImpl;
    private final LogServiceImpl logServiceImpl;
    private final MailService mailService;
     private HttpServletRequest httpServletRequest;
    @Override
    public AuthenticationResponse register(RegisterRequest request) throws AuthenticationException {
        Poste poste = posteRepository.findById(request.getPosteId()).get();
        ServicePoint servicePoint = servicePointRepository.findById(request.getServicePointId()).get();

        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new AuthenticationException("Un utilisateur avec cet email existe déjà");
        }
        // Le mot de passe est toujours généré par le système et envoyé par mail à la personne.
        final String generatedPassword = PasswordGenerator.generate();
        int totalUser = 0;
        String license = "";
        try {
            // Le fichier d'entrée
            File file = new File("data.txt");
            // Créer l'objet File Reader
            FileReader fr = new FileReader(file);
            // Créer l'objet BufferedReader
            BufferedReader br = new BufferedReader(fr);
            StringBuffer sb = new StringBuffer();
            String line;
            while ((line = br.readLine()) != null) {
                // ajoute la ligne au buffer
                sb.append(line);
                sb.append("\n");
            }
            fr.close();

            license = sb.toString();
            if (license != "") {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode licenseObj = mapper.readTree("" + license + "");

                String activationRequest = licenseObj.get("activationRequest").asText();
                String[] splitARequest = activationRequest.split(",");
                String[] splitInfo = splitARequest[1].split(":");
                totalUser = Integer.parseInt(splitInfo[1]);
            }

            // settings.put("data", sb.toString());

        } catch (IOException e) {
            e.printStackTrace();
        }

        if (license != "" && totalUser != 0) {

            long totalActuUser = userRepository.countComptesLicence();
            if (totalActuUser < totalUser) {
                // possible de créer un nouvel user
                User user = User.builder()
                        .firstandlastname(request.getFirstAndLastName())
                        .email(request.getEmail())
                        .password(passwordEncoder.encode(generatedPassword))
                        .temporaryPassword(generatedPassword)
                        .additionalrole(Role.valueOf(request.getAdditionalRole()))
                        .tel(request.getTel())
                        .poste(poste)
                        .isRa(request.isRa())
                        .servicePoint(servicePoint)
                        .createdAt(LocalDateTime.now())
                        .updatedAt(LocalDateTime.now())
                        .build();

                String code = "usr-" + UUID.randomUUID().toString().substring(0, 5);

                while (userRepository.findByCode(code).isPresent()) {
                    code = "usr-" + UUID.randomUUID().toString().substring(0, 5);
                }
                user.setCode(code);
                if (request.getAdditionalRole() == null) {
                    user.setAdditionalrole(Role.MOLDUE);
                } else {
                    user.setAdditionalrole(Role.valueOf(request.getAdditionalRole()));
                }

                user = userRepository.save(user);
                notifyUserQuotaIfCrossed(totalActuUser, totalUser);
                Log actionLog = Log
                        .builder()
                        .libelle("Création de compte Utilisateur")
                        .content("Le compte de " + user.getFirstandlastname() + " a été créé avec succès.")
                        .createdAt(LocalDateTime.now())
                        .type(LogType.INFO)
                        .userId(0L)
                        .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                        .target(LogTarget.APP)
                        .build();
                logServiceImpl.saveLog(actionLog);
                final User userForMail = user;
                // HashMap<String, Object> extras = new HashMap<>();
                // extras.put("additionalRole", user.getAdditionalrole());
                // extras.put("habilitations", user.getHabilitations());
                String jwtToken = jwtServiceImpl.generateToken(user);

                UserDto userDto = UserDto
                        .builder()
                        .id(user.getId())
                        .firstAndLastName(user.getFirstandlastname())
                        .email(user.getEmail())
                        .code(user.getCode())
                        .additionalRole(user.getAdditionalrole())
                        .isRa(user.isRa())
                        .posteDto(convertToResponse(poste))
                        .servicePointDto(convertToResponse(servicePoint))
                        .sidebarColor(user.getSidebarColor())
                        .topbarColor(user.getTopbarColor())
                        .build();
                HashMap<String, Object> content = new HashMap<String, Object>();
                content.put("user", userDto);
                content.put("token", jwtToken);

                // Envoi de mail en parallèle
                // CompletableFuture.runAsync(() -> {
                    try {
                        //envoi de mail au user
                       
                        String platform = platformName();
                        String message = AccountMails.creation(platform, userForMail.getFirstandlastname(),
                                userForMail.getEmail(), generatedPassword);
                        mailService.sendMail(userForMail.getEmail(), AccountMails.subjectCreation(platform), message, null);

                                                
                        Log successLog = Log.builder()
                            .libelle("Mail notification création compte")
                            .content("Success mail notification création compte")
                            .createdAt(LocalDateTime.now())
                            .type(LogType.INFO)
                            .userId(0L)
                            .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                            .target(LogTarget.APP)
                            .build();

                        logServiceImpl.saveLog(successLog);                                 
                    } catch (Exception e) {
                        if (e != null) {
                            Log log2 = Log
                                    .builder()
                                    .libelle("Echec mail notification création compte")
                                    .content(e.getMessage())
                                    .createdAt(LocalDateTime.now())
                                    .type(LogType.ERROR)
                                    .userId(0L)
                                    .userIpAddress(null)
                                    .target(LogTarget.APP)
                                    .build();
    
                            logServiceImpl.saveLog(log2);
                        }
                    }
                // });



                return AuthenticationResponse.builder()
                        .response(ApiResponseDto
                                .builder()
                                .status(true)
                                .content(content)
                                .build())
                        .build();
            } else {
                // bloquer la création d'user
                return AuthenticationResponse.builder()
                        .response(ApiResponseDto
                                .builder()
                                .status(false)
                                .content(ErrorResponse.builder().message(
                                        "Limite de compte utilisateur atteint. Contactez nous sur info@sicmagroup.com pour faire une demande d'augmentation.")
                                        .title("Limite de compte utilisateur atteint. Contactez nous sur info@sicmagroup.com pour faire une demande d'augmentation.")
                                        .build())
                                .build())
                        .build();
            }

        } else {
            // lincence n'existe pas donc peut pas créer d'utilisateur
            return AuthenticationResponse.builder()
            .response(ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message(
                            "Configurer votre institution avant d'effectuer cette action")
                            .title("Configurer votre institution avant d'effectuer cette action")
                            .build())
                    .build())
            .build();
        }

    }
    
    @Override
    public AuthenticationResponse publicRegister(RegisterRequest request) throws AuthenticationException {
        Poste poste = posteRepository.findById(request.getPosteId()).orElseThrow(() ->
            new RuntimeException("Poste non trouvé"));
        ServicePoint servicePoint = servicePointRepository.findById(request.getServicePointId()).orElseThrow(() ->
            new RuntimeException("Service Point non trouvé"));

        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new AuthenticationException("Error this email already exist");
        }

        int totalUser = 0;
        String license = "";
        try {
            File file = new File("data.txt");
            BufferedReader br = new BufferedReader(new FileReader(file));
            StringBuffer sb = new StringBuffer();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
            br.close();

            license = sb.toString();
            if (!license.isEmpty()) {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode licenseObj = mapper.readTree(license);
                String activationRequest = licenseObj.get("activationRequest").asText();
                String[] splitARequest = activationRequest.split(",");
                String[] splitInfo = splitARequest[1].split(":");
                totalUser = Integer.parseInt(splitInfo[1]);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }

        if (!license.isEmpty() && totalUser != 0) {
            long totalActuUser = userRepository.countComptesLicence();
            if (totalActuUser < totalUser) {
                String code = "usr-" + UUID.randomUUID().toString().substring(0, 5);
                while (userRepository.findByCode(code).isPresent()) {
                    code = "usr-" + UUID.randomUUID().toString().substring(0, 5);
                }

                User user = User.builder()
                        .firstandlastname(request.getFirstAndLastName())
                        .email(request.getEmail())
                        .password(passwordEncoder.encode(request.getPassword()))
                        .additionalrole(Role.valueOf(request.getAdditionalRole()))
                        .tel(request.getTel())
                        .poste(poste)
                        .isRa(request.isRa())
                        .isDeleted(true)
                        .isRattached(true)
                        .servicePoint(servicePoint)
                        .code(code)
                        .createdAt(LocalDateTime.now())
                        .updatedAt(LocalDateTime.now())
                        .build();

                userRepository.save(user);
                // Pas d'alerte de quota ici : la demande en attente ne prend sa place qu'à la validation (enabledUser).

                // Envoi de mail en parallèle
                // CompletableFuture.runAsync(() -> {
                    try {
                        //envoi de mail au user
                       String message = """
                        <html>
                            <body style="font-family: Arial, sans-serif; background-color: #f7f7f7; padding: 20px;">
                                <div style="max-width: 600px; margin: auto; background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); padding: 20px;">
                                    <h2 style="color: #004080; text-align: center;">Création de votre compte GPR</h2>
                                    <p>Bonjour <strong>%s</strong>,</p>
                                    <p>
                                        Votre compte a bien été créé sur la plateforme de gestion des plaintes et réclamations (<strong>GPR</strong>).
                                        <br>Veuillez noter que l’activation est en attente de validation par l’administrateur.
                                        <br>Vous serez notifié dès que votre compte sera validé.
                                    </p>
                                    <div style="margin-top: 20px; background-color: #f0f8ff; border-left: 4px solid #004080; padding: 10px 15px;">
                                        <p style="margin: 0;"><strong>Identifiants d'accès :</strong></p>
                                        <p style="margin: 5px 0;">✉️ <strong>Email :</strong> %s</p>
                                        <p style="margin: 5px 0;">🔑 <strong>Mot de passe :</strong> %s</p>
                                    </div>
                                    <p style="margin-top: 30px;">Cordialement,<br>L’équipe GPR</p>
                                    <p style="font-size: 12px; color: gray; text-align: center; margin-top: 30px;">
                                        Cet email a été généré automatiquement. Merci de ne pas y répondre.
                                    </p>
                                </div>
                            </body>
                        </html>
                    """.formatted(user.getFirstandlastname(),user.getEmail(),request.getPassword());

                        mailService.sendMail(user.getEmail(),"Création de compte",message,null);

                                                
                        Log successLog = Log.builder()
                            .libelle("Mail notification création compte")
                            .content("Success mail notification création compte")
                            .createdAt(LocalDateTime.now())
                            .type(LogType.INFO)
                            .userId(0L)
                            .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                            .target(LogTarget.APP)
                            .build();

                        logServiceImpl.saveLog(successLog);                         
                    } catch (Exception e) {
                        if (e != null) { 
                            Log log2 = Log
                                    .builder()
                                    .libelle("Echec mail notification création compte")
                                    .content(e.getMessage())
                                    .createdAt(LocalDateTime.now())
                                    .type(LogType.ERROR)
                                    .userId(0L)
                                    .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                                    .target(LogTarget.APP)
                                    .build();
    
                            logServiceImpl.saveLog(log2);
                        }
    
                    }

                // Notification aux administrateurs (H12)
                try {
                    List<Poste> h12Postes = posteRepository.findByHabilitationsContaining(Habilitation.H12.name());
                    List<User> adminUsers = new java.util.ArrayList<>();
                    for (Poste h12Poste : h12Postes) {
                        adminUsers.addAll(userRepository.findByPosteAndIsDeleted(h12Poste, false));
                    }
                    if (!adminUsers.isEmpty()) {
                        String adminMessage = """
                            <html>
                                <body style="font-family: Arial, sans-serif; background-color: #f7f7f7; padding: 20px;">
                                    <div style="max-width: 600px; margin: auto; background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); padding: 20px;">
                                        <h2 style="color: #004080; text-align: center;">Nouvelle demande de création de compte - GPR</h2>
                                        <p>Bonjour,</p>
                                        <p>
                                            Un nouvel utilisateur vient de soumettre une demande de création de compte sur la plateforme <strong>GPR</strong>.
                                            Ce compte est en attente de votre validation.
                                        </p>
                                        <div style="margin-top: 20px; background-color: #f0f8ff; border-left: 4px solid #004080; padding: 10px 15px;">
                                            <p style="margin: 0;"><strong>Informations du demandeur :</strong></p>
                                            <p style="margin: 5px 0;">👤 <strong>Nom et Prénom(s) :</strong> %s</p>
                                            <p style="margin: 5px 0;">✉️ <strong>Email :</strong> %s</p>
                                            <p style="margin: 5px 0;">📞 <strong>Téléphone :</strong> %s</p>
                                            <p style="margin: 5px 0;">💼 <strong>Poste :</strong> %s</p>
                                            <p style="margin: 5px 0;">🏢 <strong>Point de service :</strong> %s</p>
                                        </div>
                                        <p style="margin-top: 20px;">
                                            Veuillez vous connecter à la plateforme afin de valider ou rejeter cette demande.
                                        </p>
                                        <p style="margin-top: 30px;">Cordialement,<br>L'équipe GPR</p>
                                        <p style="font-size: 12px; color: gray; text-align: center; margin-top: 30px;">
                                            Cet email a été généré automatiquement. Merci de ne pas y répondre.
                                        </p>
                                    </div>
                                </body>
                            </html>
                        """.formatted(
                            user.getFirstandlastname(),
                            user.getEmail(),
                            user.getTel(),
                            poste.getLibelle(),
                            servicePoint.getLibelle()
                        );
                        mailService.sendMail(adminUsers, "Nouvelle demande de création de compte - GPR", adminMessage, null);
                        Log adminLog = Log.builder()
                            .libelle("Mail notification admin - nouvelle demande de compte")
                            .content("Notification envoyée à " + adminUsers.size() + " administrateur(s)")
                            .createdAt(LocalDateTime.now())
                            .type(LogType.INFO)
                            .userId(0L)
                            .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                            .target(LogTarget.APP)
                            .build();
                        logServiceImpl.saveLog(adminLog);
                    }
                } catch (Exception e) {
                    Log log2 = Log.builder()
                        .libelle("Echec mail notification admin - nouvelle demande de compte")
                        .content(e.getMessage())
                        .createdAt(LocalDateTime.now())
                        .type(LogType.ERROR)
                        .userId(0L)
                        .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                        .target(LogTarget.APP)
                        .build();
                    logServiceImpl.saveLog(log2);
                }
                // });

                return AuthenticationResponse.builder()
                        .response(ApiResponseDto
                                .builder()
                                .status(true)
                                .content("Inscription réussie. En attente de validation par un administrateur.")
                                .build())
                        .build();

            } else {
                return AuthenticationResponse.builder()
                        .response(ApiResponseDto
                                .builder()
                                .status(false)
                                .content(ErrorResponse.builder()
                                        .title("Limite atteinte")
                                        .message("Limite de compte utilisateur atteinte. Contactez-nous sur info@sicmagroup.com pour une extension.")
                                        .build())
                                .build())
                        .build();
            }
        } else {
            return AuthenticationResponse.builder()
                    .response(ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder()
                                    .title("Licence manquante")
                                    .message("Configurer votre institution avant d'effectuer cette action")
                                    .build())
                            .build())
                    .build();
        }
    }

    // Alerte admin (H12) quand la création d'un compte fait franchir le seuil de 80%
    // du quota de comptes autorisé par la licence (déclenchée une seule fois, au
    // moment précis où le seuil est franchi, pas à chaque compte créé au-delà).
    private void notifyUserQuotaIfCrossed(long countBeforeCreation, int totalUser) {
        if (totalUser <= 0) {
            return;
        }
        long countAfterCreation = countBeforeCreation + 1;
        double pctBefore = (countBeforeCreation * 100.0) / totalUser;
        double pctAfter = (countAfterCreation * 100.0) / totalUser;
        if (pctBefore >= 80 || pctAfter < 80) {
            return;
        }
        try {
            List<Poste> h12Postes = posteRepository.findByHabilitationsContaining(Habilitation.H12.name());
            List<User> adminUsers = new ArrayList<>();
            for (Poste h12Poste : h12Postes) {
                adminUsers.addAll(userRepository.findByPosteAndIsDeleted(h12Poste, false));
            }
            if (adminUsers.isEmpty()) {
                return;
            }
            String message = """
                <html>
                    <body style="font-family: Arial, sans-serif; background-color: #f7f7f7; padding: 20px;">
                        <div style="max-width: 600px; margin: auto; background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); padding: 20px;">
                            <h2 style="color: #b45309; text-align: center;">⚠ Quota de comptes utilisateurs bientôt atteint - GPR</h2>
                            <p>Bonjour,</p>
                            <p>
                                Le nombre de comptes utilisateurs créés sur votre plateforme <strong>GPR</strong> a atteint
                                <strong>%d%%</strong> de la limite autorisée par votre licence.
                            </p>
                            <div style="margin-top: 20px; background-color: #fffbeb; border-left: 4px solid #d97706; padding: 10px 15px;">
                                <p style="margin: 0;"><strong>Comptes créés :</strong> %d / %d</p>
                            </div>
                            <p style="margin-top: 20px;">
                                Veuillez contacter SICMA (info@sicmagroup.com) si vous souhaitez augmenter cette limite.
                            </p>
                            <p style="margin-top: 30px;">Cordialement,<br>L'équipe GPR</p>
                            <p style="font-size: 12px; color: gray; text-align: center; margin-top: 30px;">
                                Cet email a été généré automatiquement. Merci de ne pas y répondre.
                            </p>
                        </div>
                    </body>
                </html>
            """.formatted((int) Math.round(pctAfter), countAfterCreation, totalUser);
            mailService.sendMail(adminUsers, "Alerte : quota de comptes utilisateurs bientôt atteint - GPR", message, null);
            Log adminLog = Log.builder()
                .libelle("Mail notification admin - quota utilisateurs 80%")
                .content("Notification envoyée à " + adminUsers.size() + " administrateur(s) (" + countAfterCreation + "/" + totalUser + ")")
                .createdAt(LocalDateTime.now())
                .type(LogType.WARNING)
                .userId(0L)
                .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                .target(LogTarget.APP)
                .build();
            logServiceImpl.saveLog(adminLog);
        } catch (Exception e) {
            Log log2 = Log.builder()
                .libelle("Echec mail notification admin - quota utilisateurs 80%")
                .content(e.getMessage())
                .createdAt(LocalDateTime.now())
                .type(LogType.ERROR)
                .userId(0L)
                .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                .target(LogTarget.APP)
                .build();
            logServiceImpl.saveLog(log2);
        }
    }

    private int getMaxUsersFromLicense() {
        try {
            File file = new File("data.txt");
            BufferedReader br = new BufferedReader(new FileReader(file));
            StringBuffer sb = new StringBuffer();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append("\n");
            }
            br.close();
            String license = sb.toString();
            if (!license.isEmpty()) {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode licenseObj = mapper.readTree(license);
                String activationRequest = licenseObj.get("activationRequest").asText();
                String[] splitARequest = activationRequest.split(",");
                String[] splitInfo = splitARequest[1].split(":");
                return Integer.parseInt(splitInfo[1]);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return 0;
    }

    @Override
    public AuthenticationResponse authenticate(AuthenticationRequest request) {
        User user;
        User userFirst = userRepository
            .findByEmail(request.getEmail())
            .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));
        
        if (userFirst.isDeleted()) {
            String logMsg = userFirst.isRattached()
                ? "Tentative de connexion sur un compte en attente de validation : " + request.getEmail()
                : "Tentative de connexion sur un compte désactivé : " + request.getEmail();
            String userMsg = userFirst.isRattached()
                ? "Votre compte est en attente de validation par un administrateur."
                : "Votre compte est désactivé. Veuillez contacter votre administrateur.";

            Log log = Log.builder()
                .libelle("Echec Authentification")
                .content(logMsg)
                .createdAt(LocalDateTime.now())
                .type(LogType.ERROR)
                .userId(0L)
                .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                .target(LogTarget.APP)
                .build();
            logServiceImpl.saveLog(log);

            return AuthenticationResponse.builder()
                .response(ApiResponseDto.builder()
                    .status(false)
                    .content(Map.of("message", userMsg))
                    .build())
                .build();
        }
        try {
             user = userRepository.findByEmailAndIsDeleted(request.getEmail(),false).orElseThrow();
        } catch (Exception e) {
            Log log = Log.builder()
                .libelle("Echec Authentification")
                .content("Tentative échouée pour : " + request.getEmail())
                .createdAt(LocalDateTime.now())
                .type(LogType.ERROR)
                .userId(0L)
                .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                .target(LogTarget.APP)
                .build();
            logServiceImpl.saveLog(log);

            return AuthenticationResponse.builder()
                .response(ApiResponseDto.builder()
                    .status(false)
                    .content(null)
                    .build())
                .build();
        }
        

        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
        } catch (Exception e) {
            Log log = Log.builder()
                .libelle("Echec Authentification")
                .content("Mot de passe incorrect pour : " + request.getEmail())
                .createdAt(LocalDateTime.now())
                .type(LogType.ERROR)
                .userId(0L)
                .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                .target(LogTarget.APP)
                .build();
            logServiceImpl.saveLog(log);

            return AuthenticationResponse.builder()
                .response(ApiResponseDto.builder()
                    .status(false)
                    .content(Map.of("message", "Email ou mot de passe incorrect."))
                    .build())
                .build();
        }

        String jwtToken = jwtServiceImpl.generateToken(user);
        Log successLog = Log.builder()
            .libelle("Authentification")
            .content("L'utilisateur " + user.getFirstandlastname() + " s'est authentifié avec succès.")
            .createdAt(LocalDateTime.now())
            .type(LogType.INFO)
            .userId(user.getId())
            .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
            .target(LogTarget.APP)
            .build();
       logServiceImpl.saveLog(successLog);

        UserDto userDto = convertToDto(user);
        // get setting info
        // servicePopint
        List<ServicePoint> allServicePoints = servicePointRepository.findByIsDeleted(false);
        List<ServicePointDto> allServicePointDtos = allServicePoints.stream().map(this::convertToDto)
                .collect(Collectors.toList());
        // poste
        List<Poste> allPostes = posteRepository.findByIsDeleted(false);
        List<PosteDto> allPosteDtos = allPostes.stream().map(this::convertToDto).collect(Collectors.toList());
        // Product
        List<Product> allProducts = productRepository.findByIsDeleted(false);
        List<ProductDto> allProductDtos = allProducts.stream().map(this::convertToDto).collect(Collectors.toList());
        // objet
        List<Objet> allObjets = objetRepository.findByIsDeleted(false);
        List<ObjetResponse> allObjetDtos = allObjets.stream().map(this::convertToResponse).collect(Collectors.toList());
        // language
        List<Language> allLanguages = languageRepository.findByIsDeleted(false);
        List<LanguageDto> allLanguageDtos = allLanguages.stream().map(this::convertToDto).collect(Collectors.toList());
        // collectionChannel
        List<CollectionChannel> allCollectionChannels = collectionChannelRespository.findByIsDeleted(false);
        List<CollectionChannelDto> allCollectionChannelDtos = allCollectionChannels.stream().map(this::convertToDto)
                .collect(Collectors.toList());
        // ExternalRecourse
        List<ExternalRecourse> allExternalRecourses = externalRecourseRepository.findByIsDeleted(false);
        List<ExternalRecourseDto> allExternalRecourseDtos = allExternalRecourses.stream().map(this::convertToDto)
                .collect(Collectors.toList());
        // User
        List<User> allUsers = userRepository.findByIsDeleted(false);
        List<UserDto> allUserDtos = allUsers.stream().map(this::convertToDto).collect(Collectors.toList());
        // existing solutions
        List<ExistingSolutionResponse> allExistingSolutions = existingSolutionRepository.findAll().stream()
                .map(this::convertToResponse).collect(Collectors.toList());
        // categorie objet
        List<CategorieObjetDto> allCategorieObjetDtos = categorieObjetRepository.findAll().stream()
                .map(this::convertToDto).collect(Collectors.toList());
        // institution
        // Settings
        HashMap<String, Object> settings = new HashMap<String, Object>();
        try {
            Setting setting = settingServiceImpl.getbySlug(Constante.INSTITUTION_SLUG);
            ObjectMapper objectMapper = new ObjectMapper();
            InstitutionRequest institutionRequest = objectMapper.readValue(setting.getValue(),
                    InstitutionRequest.class);
            settings.put("institution", institutionRequest);
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        try {
           
            Setting mail = settingServiceImpl.getbySlug(Constante.MAIL_SLUG);
            ObjectMapper objectMapper = new ObjectMapper();
            MailRequest mailRequest = objectMapper.readValue(mail.getValue(), MailRequest.class);
            mailRequest.setPwd(null); // le mot de passe SMTP ne quitte jamais le serveur
            settings.put("mail", mailRequest);

        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        try {
        
            Setting sms = settingServiceImpl.getbySlug(Constante.SMS_SLUG);
            ObjectMapper objectMapper = new ObjectMapper();
            SmsRequest smsRequest = objectMapper.readValue(sms.getValue(), SmsRequest.class);
            smsRequest.setValMdp(null); // le mot de passe SMS ne quitte jamais le serveur
            settings.put("sms", smsRequest);


        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        try {
            Setting bot = settingServiceImpl.getbySlug(Constante.BOT_SLUG);
            ObjectMapper objectMapper = new ObjectMapper();
            BotRequest botRequest = objectMapper.readValue(bot.getValue(), BotRequest.class);
            settings.put("bot", botRequest);
        } catch (Exception e) {
            e.printStackTrace();
        }

  // Apparence (couleurs institution — module payant)
        try {
            Setting appearance = settingServiceImpl.getbySlug(Constante.APPEARANCE_SLUG);
            ObjectMapper objectMapper = new ObjectMapper();
            AppearanceRequest appearanceRequest = objectMapper.readValue(appearance.getValue(), AppearanceRequest.class);
            settings.put("appearance", appearanceRequest);
        } catch (Exception e) {
            // Pas encore configuré — normal au premier démarrage
        }
        settings.put("appearanceVisible", settingServiceImpl.isAppearanceVisible());

        // Modules actifs — lus depuis app-modules en BDD (même pattern que app-mail)
        try {
            Setting modulesSetting = settingServiceImpl.getbySlug(Constante.MODULES_SLUG);
            ObjectMapper modulesMapper = new ObjectMapper();
            java.util.List<String> moduleList = modulesMapper.readValue(
                modulesSetting.getValue(),
                new com.fasterxml.jackson.core.type.TypeReference<java.util.List<String>>() {}
            );
            settings.put("modules", moduleList);
        } catch (Exception e) {
            settings.put("modules", new java.util.ArrayList<>());
        }

        settings.put("servicePoints", allServicePointDtos);
        settings.put("postes", allPosteDtos);
        settings.put("products", allProductDtos);
        settings.put("objets", allObjetDtos);
        settings.put("languages", allLanguageDtos);
        settings.put("collectionChannels", allCollectionChannelDtos);
        settings.put("externalRecourses", allExternalRecourseDtos);
        settings.put("users", allUserDtos);
        settings.put("help", faqServiceImpl.getHelp());
        settings.put("presolution", allExistingSolutions);
        settings.put("categorie_objet", allCategorieObjetDtos);
        settings.put("others", SettingSecrets.withoutSecrets(settingServiceImpl.getAll()));

        // recuperer le contenu du fichier data
        // settingServiceImpl.updateLicence();
        try {
            // Le fichier d'entrée
            File file = new File("data.txt");
            // Créer l'objet File Reader
            FileReader fr = new FileReader(file);
            // Créer l'objet BufferedReader
            BufferedReader br = new BufferedReader(fr);
            StringBuffer sb = new StringBuffer();
            String line;
            while ((line = br.readLine()) != null) {
                // ajoute la ligne au buffer
                sb.append(line);
                sb.append("\n");
            }
            fr.close();
            settings.put("data", sb.toString());

        } catch (IOException e) {
            settings.put("data", "");
            e.printStackTrace();
        }

        HashMap<String, Object> content = new HashMap<String, Object>();
        content.put("user", userDto);
        content.put("token", jwtToken);
        content.put("settings", settings);
        return AuthenticationResponse.builder()
                .response(ApiResponseDto
                        .builder()
                        .status(true)
                        .content(content)
                        .build())
                .build();
    }

    @Override
    public ResponseEntity<ApiResponseDto> getAuthData() {
        User user;
      
        try {
            UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
                    .getPrincipal();
            user = getByEmail(userDetails.getUsername());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message("No token")
                                    .title("Votre compte ou token n'est plus valable").build())
                            .build());

        }

        UserDto userDto = convertToDto(user);
        // get setting info
        List<ServicePoint> allServicePoints = servicePointRepository.findByIsDeleted(false);
        List<ServicePointDto> allServicePointDtos = allServicePoints.stream().map(this::convertToDto)
                .collect(Collectors.toList());
        // poste
        List<Poste> allPostes = posteRepository.findByIsDeleted(false);
        List<PosteDto> allPosteDtos = allPostes.stream().map(this::convertToDto).collect(Collectors.toList());
        // Product
        List<Product> allProducts = productRepository.findByIsDeleted(false);
        List<ProductDto> allProductDtos = allProducts.stream().map(this::convertToDto).collect(Collectors.toList());
        // objet
        List<Objet> allObjets = objetRepository.findByIsDeleted(false);
        List<ObjetResponse> allObjetDtos = allObjets.stream().map(this::convertToResponse).collect(Collectors.toList());
        // language
        List<Language> allLanguages = languageRepository.findByIsDeleted(false);
        List<LanguageDto> allLanguageDtos = allLanguages.stream().map(this::convertToDto).collect(Collectors.toList());
        // collectionChannel
        List<CollectionChannel> allCollectionChannels = collectionChannelRespository.findByIsDeleted(false);
        List<CollectionChannelDto> allCollectionChannelDtos = allCollectionChannels.stream().map(this::convertToDto)
                .collect(Collectors.toList());
        // ExternalRecourse
        List<ExternalRecourse> allExternalRecourses = externalRecourseRepository.findByIsDeleted(false);
        List<ExternalRecourseDto> allExternalRecourseDtos = allExternalRecourses.stream().map(this::convertToDto)
                .collect(Collectors.toList());
        // User
        List<User> allUsers = userRepository.findByIsDeleted(false);
        List<UserDto> allUserDtos = allUsers.stream().map(this::convertToDto).collect(Collectors.toList());
        // existing solutions
        List<ExistingSolutionResponse> allExistingSolutions = existingSolutionRepository.findAll().stream()
                .map(this::convertToResponse).collect(Collectors.toList());
        // categorie objet
        List<CategorieObjetDto> allCategorieObjetDtos = categorieObjetRepository.findAll().stream()
                .map(this::convertToDto).collect(Collectors.toList());
        // institution
        // Settings
        HashMap<String, Object> settings = new HashMap<String, Object>();
        try {
            Setting setting = settingServiceImpl.getbySlug(Constante.INSTITUTION_SLUG);
            ObjectMapper objectMapper = new ObjectMapper();
            InstitutionRequest institutionRequest = objectMapper.readValue(setting.getValue(),
                    InstitutionRequest.class);
            settings.put("institution", institutionRequest);
        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        try {
           
            Setting mail = settingServiceImpl.getbySlug(Constante.MAIL_SLUG);
            ObjectMapper objectMapper = new ObjectMapper();
            MailRequest mailRequest = objectMapper.readValue(mail.getValue(), MailRequest.class);
            mailRequest.setPwd(null); // le mot de passe SMTP ne quitte jamais le serveur
            settings.put("mail", mailRequest);

        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        try {
        
            Setting sms = settingServiceImpl.getbySlug(Constante.SMS_SLUG);
            ObjectMapper objectMapper = new ObjectMapper();
            SmsRequest smsRequest = objectMapper.readValue(sms.getValue(), SmsRequest.class);
            smsRequest.setValMdp(null); // le mot de passe SMS ne quitte jamais le serveur
            settings.put("sms", smsRequest);


        } catch (Exception e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        try {
            Setting bot = settingServiceImpl.getbySlug(Constante.BOT_SLUG);
            ObjectMapper objectMapper = new ObjectMapper();
            BotRequest botRequest = objectMapper.readValue(bot.getValue(), BotRequest.class);
            settings.put("bot", botRequest);
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Apparence (couleurs institution — module payant)
        try {
            Setting appearance = settingServiceImpl.getbySlug(Constante.APPEARANCE_SLUG);
            ObjectMapper objectMapper = new ObjectMapper();
            AppearanceRequest appearanceRequest = objectMapper.readValue(appearance.getValue(), AppearanceRequest.class);
            settings.put("appearance", appearanceRequest);
        } catch (Exception e) {
            // Pas encore configuré — normal au premier démarrage
        }
        settings.put("appearanceVisible", settingServiceImpl.isAppearanceVisible());

        // Modules actifs — lus depuis app-modules en BDD (même pattern que app-mail)
        try {
            Setting modulesSetting = settingServiceImpl.getbySlug(Constante.MODULES_SLUG);
            ObjectMapper modulesMapper = new ObjectMapper();
            java.util.List<String> moduleList = modulesMapper.readValue(
                modulesSetting.getValue(),
                new com.fasterxml.jackson.core.type.TypeReference<java.util.List<String>>() {}
            );
            settings.put("modules", moduleList);
        } catch (Exception e) {
            settings.put("modules", new java.util.ArrayList<>());
        }

        settings.put("servicePoints", allServicePointDtos);
        settings.put("postes", allPosteDtos);
        settings.put("products", allProductDtos);
        settings.put("objets", allObjetDtos);
        settings.put("languages", allLanguageDtos);
        settings.put("collectionChannels", allCollectionChannelDtos);
        settings.put("externalRecourses", allExternalRecourseDtos);
        settings.put("users", allUserDtos);
        settings.put("help", faqServiceImpl.getHelp());
        settings.put("presolution", allExistingSolutions);
        settings.put("categorie_objet", allCategorieObjetDtos);
        settings.put("others", SettingSecrets.withoutSecrets(settingServiceImpl.getAll()));

        // recuperer le contenu du fichier data
        // settingServiceImpl.updateLicence();
        try {
            // Le fichier d'entrée
            File file = new File("data.txt");
            // Créer l'objet File Reader
            FileReader fr = new FileReader(file);
            // Créer l'objet BufferedReader
            BufferedReader br = new BufferedReader(fr);
            StringBuffer sb = new StringBuffer();
            String line;
            while ((line = br.readLine()) != null) {
                // ajoute la ligne au buffer
                sb.append(line);
                sb.append("\n");
            }
            fr.close();
            settings.put("data", sb.toString());

        } catch (IOException e) {
            settings.put("data", "");
            e.printStackTrace();
        }

        HashMap<String, Object> content = new HashMap<String, Object>();
        

        content.put("user", userDto);
        content.put("settings", settings);
        return ResponseEntity.ok(ApiResponseDto
                .builder()
                .status(true)
                .content(content)
                .build());

    }

    @Override
    public ResponseEntity<ApiResponseDto> forgetPassword(ForgetPasswordRequest request) {

        try {

            User user = userRepository.findByEmailAndIsDeleted(request.getEmail(),false).orElseThrow();
            char[] password = PasswordGenerator.generate().toCharArray();

            List<User> userMailTo = new ArrayList<>();
            userMailTo.add(user);
            
            // Envoi de mail en parallèle
            // CompletableFuture.runAsync(() -> {
                try {
                    String message = """
                        <html>
                            <body style="font-family: Arial, sans-serif; background-color: #f7f7f7; padding: 20px;">
                                <div style="max-width: 600px; margin: auto; background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); padding: 20px;">
                                    <h2 style="color: #004080; text-align: center;">Réinitialisation de mot de passe - GPR</h2>
                                    
                                    <p>Bonjour <strong>%s</strong>,</p>
                                    <p>
                                        Votre mot de passe a été <strong>réinitialisé avec succès</strong> sur la plateforme
                                        de gestion des plaintes et réclamations (<strong>GPR</strong>).
                                    </p>
                                    
                                    <div style="margin-top: 20px; background-color: #f0f8ff; border-left: 4px solid #004080; padding: 10px 15px;">
                                        <p style="margin: 0;"><strong>Vos informations de connexion :</strong></p>
                                        <p style="margin: 5px 0;">✉️ <strong>Email :</strong> %s</p>
                                        <p style="margin: 5px 0;">🔑 <strong>Mot de passe :</strong> %s</p>
                                    </div>

                                    <p style="margin-top: 25px; color: #cc0000; font-size: 0.9em;">
                                        ⚠️ Ce message contient des informations sensibles. Ne le partagez avec personne.
                                    </p>

                                    <p style="margin-top: 30px;">Cordialement,<br>L’équipe GPR</p>

                                    <p style="font-size: 12px; color: gray; text-align: center; margin-top: 30px;">
                                        Cet email a été généré automatiquement. Merci de ne pas y répondre.
                                    </p>
                                </div>
                            </body>
                        </html>
                    """.formatted(user.getFirstandlastname(),user.getEmail(),new String(password));


                        mailService.sendMail(userMailTo,"Réinitialisation de mot de passe - GPR",message,null);
                        Log successLog = Log.builder()
                            .libelle("Mail notification mot de passe oublié")
                            .content("Success mail notification mot de passe oublié")
                            .createdAt(LocalDateTime.now())
                            .type(LogType.INFO)
                            .userId(0L)
                            .userIpAddress("")
                            .target(LogTarget.APP)
                            .build();

                        logServiceImpl.saveLog(successLog);                     
                } catch (Exception e) {
                    if (e != null) {
                        Log log2 = Log
                            .builder()
                            .libelle("Echec mail notification mot de passe oublié")
                            .content(e.getMessage())
                            .createdAt(LocalDateTime.now())
                            .type(LogType.ERROR)
                            .userId(0L)
                            .userIpAddress(null)
                            .target(LogTarget.APP)
                            .build();

                        logServiceImpl.saveLog(log2);
                    }
                }
            // });
            
            user.setPassword(passwordEncoder.encode(new String(password)));
            // demande faite par la personne elle-même : aucun administrateur ne doit pouvoir relire ce mot de passe
            user.setTemporaryPassword(null);
            userRepository.save(user);

            return ResponseEntity.ok(ApiResponseDto
                    .builder()
                    .status(true)
                    .build());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage())
                                    .title("Erreur").build())
                            .build());
        }
    }
    

    @Override
    public HashMap<String, Object> exportConfig(ConfigExportEnum type) {
        HashMap<String, Object> result = new HashMap<>();
        result.put("type", type.name());

        if (type.equals(ConfigExportEnum.claims) || type.equals(ConfigExportEnum.denunciations)) {
            ClaimType claimType = type.equals(ConfigExportEnum.claims) ? ClaimType.CLAIM : ClaimType.DENUNCIACION;
            try {
                List<Claim> claims = claimRepository.findByTypeAndIsDeletedFalse(claimType);
                List<ClaimDto> claimDtos = claims.stream().map((Claim claim) -> {
                    return modelMapper.map(claim, ClaimDto.class);
                })
                        .collect(Collectors.toList());

                result.put("data", claimDtos);
                result.put("totals", claimDtos.size());
            } catch (Exception e) {
                result.put("data", "NULL");
                result.put("totals", 0);
            }
        } else if (type.equals(ConfigExportEnum.suggestions)) {
            try {
                List<Suggestion> suggestions = suggestionRepository.findAll();
                List<SuggestionDto> suggestionDtos = suggestions.stream().map((Suggestion suggest) -> {
                    return modelMapper.map(suggest, SuggestionDto.class);
                })
                        .collect(Collectors.toList());

                result.put("data", suggestionDtos);
                result.put("totals", suggestionDtos.size());
            } catch (Exception e) {
                result.put("data", "NULL");
                result.put("totals", 0);

            }
        }

        else if (type.equals(ConfigExportEnum.configs)) {
            List<ServicePoint> allServicePoints = servicePointRepository.findAll();
            List<ServicePointDto> allServicePointDtos = allServicePoints.stream().map(this::convertToDto)
                    .collect(Collectors.toList());
            
            List<Poste> allPostes = posteRepository.findByIsDeleted(false);
            List<PosteDto> allPosteDtos = allPostes.stream().map(this::convertToDto).collect(Collectors.toList());
            // Product
            List<Product> allProducts = productRepository.findByIsDeleted(false);
            List<ProductDto> allProductDtos = allProducts.stream().map(this::convertToDto).collect(Collectors.toList());
            // objet
            List<Objet> allObjets = objetRepository.findByIsDeleted(false);
            List<ObjetResponse> allObjetDtos = allObjets.stream().map(this::convertToResponse)
                    .collect(Collectors.toList());
            // language
            List<Language> allLanguages = languageRepository.findByIsDeleted(false);
            List<LanguageDto> allLanguageDtos = allLanguages.stream().map(this::convertToDto)
                    .collect(Collectors.toList());
            // collectionChannel
            List<CollectionChannel> allCollectionChannels = collectionChannelRespository.findByIsDeleted(false);
            List<CollectionChannelDto> allCollectionChannelDtos = allCollectionChannels.stream().map(this::convertToDto)
                    .collect(Collectors.toList());
            // ExternalRecourse
            List<ExternalRecourse> allExternalRecourses = externalRecourseRepository.findByIsDeleted(false);
            List<ExternalRecourseDto> allExternalRecourseDtos = allExternalRecourses.stream().map(this::convertToDto)
                    .collect(Collectors.toList());
            // User
            List<User> allUsers = userRepository.findByIsDeleted(false);
            List<UserDto> allUserDtos = allUsers.stream().map(this::convertToDto).collect(Collectors.toList());
            // existing solutions
            List<ExistingSolutionResponse> allExistingSolutions = existingSolutionRepository.findAll().stream()
                    .map(this::convertToResponse).collect(Collectors.toList());
            // categorie objet
            List<CategorieObjetDto> allCategorieObjetDtos = categorieObjetRepository.findAll().stream()
                    .map(this::convertToDto).collect(Collectors.toList());
            // institution
            // Settings
            HashMap<String, Object> settings = new HashMap<String, Object>();
            try {
                Setting setting = settingServiceImpl.getbySlug(Constante.INSTITUTION_SLUG);
                ObjectMapper objectMapper = new ObjectMapper();
                InstitutionRequest institutionRequest = objectMapper.readValue(setting.getValue(),
                        InstitutionRequest.class);
                settings.put("institution", institutionRequest);
            } catch (Exception e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
            try {

                Setting mail = settingServiceImpl.getbySlug(Constante.MAIL_SLUG);
                ObjectMapper objectMapper = new ObjectMapper();
                MailRequest mailRequest = objectMapper.readValue(mail.getValue(), MailRequest.class);
                mailRequest.setPwd(null); // le mot de passe SMTP ne quitte jamais le serveur
                settings.put("mail", mailRequest);

            } catch (Exception e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
            try {

                Setting sms = settingServiceImpl.getbySlug(Constante.SMS_SLUG);
                ObjectMapper objectMapper = new ObjectMapper();
                SmsRequest smsRequest = objectMapper.readValue(sms.getValue(), SmsRequest.class);
                smsRequest.setValMdp(null); // le mot de passe SMS ne quitte jamais le serveur
                settings.put("sms", smsRequest);

            } catch (Exception e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
            try {

                Setting bot = settingServiceImpl.getbySlug(Constante.BOT_SLUG);
                ObjectMapper objectMapper = new ObjectMapper();
                BotRequest botRequest = objectMapper.readValue(bot.getValue(), BotRequest.class);
                settings.put("bot", botRequest);

            } catch (Exception e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }

            settings.put("servicePoints", allServicePointDtos);
            settings.put("postes", allPosteDtos);
            settings.put("products", allProductDtos);
            settings.put("objets", allObjetDtos);
            settings.put("languages", allLanguageDtos);
            settings.put("collectionChannels", allCollectionChannelDtos);
            settings.put("externalRecourses", allExternalRecourseDtos);
            settings.put("users", allUserDtos);
            settings.put("help", faqServiceImpl.getHelp());
            settings.put("presolution", allExistingSolutions);
            settings.put("categorie_objet", allCategorieObjetDtos);
            settings.put("others", SettingSecrets.withoutSecrets(settingServiceImpl.getAll()));

            
            result.put("data", settings);
        }

        // }

        return result;
    }
    
    /** Nom de l'institution pour les mails de compte ; « GPR » si elle n'est pas renseignée. */
    private String platformName() {
        try {
            Setting setting = settingServiceImpl.getbySlug(Constante.INSTITUTION_SLUG);
            InstitutionRequest institution = new ObjectMapper().readValue(setting.getValue(), InstitutionRequest.class);
            String name = institution.getDenomination();
            if (name != null && !name.isBlank()) {
                return name.trim();
            }
        } catch (Exception e) {
            // paramètre absent ou illisible : nom générique
        }
        return "GPR";
    }

    /** Administrateur connecté (pour tracer qui consulte ou réinitialise un mot de passe), ou null. */
    private User connectedUserOrNull() {
        try {
            UserDetails userDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            return getByEmail(userDetails.getUsername());
        } catch (Exception e) {
            return null;
        }
    }

    private void logPasswordAction(String libelle, String action, User target) {
        User admin = connectedUserOrNull();
        logServiceImpl.saveLog(Log.builder()
                .libelle(libelle)
                .content("Le mot de passe de " + target.getFirstandlastname() + " a été " + action + " par "
                        + (admin != null ? admin.getFirstandlastname() + " (" + admin.getEmail() + ")" : "un administrateur") + ".")
                .createdAt(LocalDateTime.now())
                .type(LogType.INFO)
                .userId(admin != null ? admin.getId() : 0L)
                .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                .target(LogTarget.APP)
                .build());
    }

    /** Mot de passe temporaire encore valable (jamais changé par la personne), ou null. Chaque consultation est tracée. */
    public String getTemporaryPassword(Long id) throws NotFoundException {
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException());
        if (user.getTemporaryPassword() != null) {
            logPasswordAction("Consultation du mot de passe temporaire", "consulté", user);
        }
        return user.getTemporaryPassword();
    }

    /** Génère un nouveau mot de passe temporaire, l'enregistre, l'envoie par mail et le renvoie. */
    public String resetPassword(Long id) throws NotFoundException {
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException());
        String password = PasswordGenerator.generate();
        user.setPassword(passwordEncoder.encode(password));
        user.setTemporaryPassword(password);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        try {
            String platform = platformName();
            mailService.sendMail(user.getEmail(), AccountMails.subjectReset(platform),
                    AccountMails.reset(platform, user.getFirstandlastname(), user.getEmail(), password), null);
        } catch (Exception e) {
            logServiceImpl.saveLog(Log.builder()
                    .libelle("Echec mail réinitialisation mot de passe")
                    .content(e.getMessage())
                    .createdAt(LocalDateTime.now())
                    .type(LogType.ERROR)
                    .userId(0L)
                    .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                    .target(LogTarget.APP)
                    .build());
        }
        logPasswordAction("Réinitialisation du mot de passe", "réinitialisé", user);
        return password;
    }

    private ExistingSolutionResponse convertToResponse(ExistingSolution exSolution) {
        ExistingSolutionResponse existingSolutionResponse = modelMapper.map(exSolution, ExistingSolutionResponse.class);
        return existingSolutionResponse;
    }

    private ObjetResponse convertToResponse(Objet objet) {
        ObjetResponse objetResponse = modelMapper.map(objet, ObjetResponse.class);
        if (objet.getExistingSolutions() != null) {
            objetResponse.setExistingSolutions(
                    objet.getExistingSolutions().stream().map(this::convertToResponse).collect(Collectors.toList()));
        }

        if (objet.getCategorie() != null) {
            objetResponse.setCategorie(null);
            objetResponse.setCategorie(convertToDto(objet.getCategorie()));
        }

        return objetResponse;
    }

    private CategorieObjetDto convertToDto(CategorieObjet categorieObjet) {
        CategorieObjetDto dto = modelMapper.map(categorieObjet, CategorieObjetDto.class);
        return dto;
    }

    private ExistingSolutionDto convertToDto(ExistingSolution solution) {
        ExistingSolutionDto existingSolutionDto = modelMapper.map(solution, ExistingSolutionDto.class);
        existingSolutionDto.setObjetDto(convertToDto(solution.getObjet()));
        return existingSolutionDto;
    }

    private UserDto convertToDto(User user) {
        UserDto userDto = modelMapper.map(user, UserDto.class);
        userDto.setPosteDto(convertToResponse(user.getPoste()));
        userDto.setServicePointDto(convertToResponse(user.getServicePoint()));
        return userDto;
    }

    private ServicePointDto convertToDto(ServicePoint servicepoint1) {
        ServicePointDto servicePointDto = modelMapper.map(servicepoint1, ServicePointDto.class);
        return servicePointDto;
    }

    private PosteDto convertToDto(Poste poste1) {
        PosteDto posteDto = modelMapper.map(poste1, PosteDto.class);
        return posteDto;
    }

    private PosteResponse convertToResponse(Poste poste1) {
        PosteResponse posteResponse = modelMapper.map(poste1, PosteResponse.class);
        return posteResponse;
    }

    private ServicePointResponse convertToResponse(ServicePoint servicepoint1) {
        ServicePointResponse servicePointResponse = modelMapper.map(servicepoint1, ServicePointResponse.class);
        if (servicepoint1 != null) {
            servicePointResponse.setDirectionId(servicepoint1.getDirection_id());
            if (servicepoint1.getDirection_id() != null) {
                servicePointRepository.findById(servicepoint1.getDirection_id())
                    .ifPresent(parent -> servicePointResponse.setDirectionLibelle(parent.getLibelle()));
            }
        }
        return servicePointResponse;
    }

    private ProductDto convertToDto(Product product) {
        ProductDto productDto = modelMapper.map(product, ProductDto.class);
        return productDto;
    }

    private ObjetDto convertToDto(Objet objet) {
        ObjetDto objetDto = new ObjetDto();
        if (objet.getCategorie() != null) {
            objetDto.setCategorie(objet.getCategorie().getId());
        }

        objetDto.setCreatedAt(objet.getCreatedAt());
        objetDto.setUpdatedAt(objet.getUpdatedAt());
        objetDto.setDescription(objet.getDescription());
        objetDto.setLibelle(objet.getLibelle());
        objetDto.setRisqueLevel(objet.getRisqueLevel());
        objetDto.setProcessingTime(objet.getProcessingTime());
        objetDto.setTakeoverHours(objet.getTakeoverHours());
        objetDto.setId(objet.getId());
        return objetDto;
    }

    private LanguageDto convertToDto(Language language) {
        LanguageDto languageDto = modelMapper.map(language, LanguageDto.class);
        return languageDto;
    }

    private CollectionChannelDto convertToDto(CollectionChannel collectionChannel) {
        CollectionChannelDto collectionChannelDto = modelMapper.map(collectionChannel, CollectionChannelDto.class);
        return collectionChannelDto;
    }

    private ExternalRecourseDto convertToDto(ExternalRecourse externalRecourse) {
        ExternalRecourseDto externalRecourseDto = modelMapper.map(externalRecourse, ExternalRecourseDto.class);
        return externalRecourseDto;
    }

    private User convertFromDtoToEntity(UserDto userDto) {
        User user = modelMapper.map(userDto, User.class);

        if (user.getId() != null) {
            // ServicePoint oldServicePoint = serviceImpl.getById(servicePointDto.getId());

        } else {

        }
        return user;
    }

    private Poste convertFromDtoToEntity(PosteDto posteDto) {
        Poste poste = modelMapper.map(posteDto, Poste.class);

        if (poste.getId() != null) {
            // ServicePoint oldServicePoint = serviceImpl.getById(servicePointDto.getId());
            poste.setUpdatedAt(LocalDateTime.now());

            if (posteDto.isDeleted()) {
                poste.setDeleted(posteDto.isDeleted());
                poste.setDeletedAt(LocalDateTime.now());
            }

        } else {
            poste.setCreatedAt(LocalDateTime.now());
            poste.setDeleted(false);
        }
        return poste;
    }

    private ServicePoint convertFromDtoToEntity(ServicePointDto servicePointDto) {
        ServicePoint servicePoint = modelMapper.map(servicePointDto, ServicePoint.class);

        if (servicePointDto.getId() != null) {
            // ServicePoint oldServicePoint = serviceImpl.getById(servicePointDto.getId());
            servicePoint.setUpdatedAt(LocalDateTime.now());

            if (servicePointDto.isDeleted()) {
                servicePoint.setDeleted(servicePointDto.isDeleted());
                servicePoint.setDeletedAt(LocalDateTime.now());
            }

        } else {
            servicePoint.setCreatedAt(LocalDateTime.now());
            servicePoint.setDeleted(false);
        }
        return servicePoint;
    }

    @Override
    public List<User> getAll() {
        return userRepository.findByIsDeleted(false);
    }

    @Override
    public List<User> getAllDeleted() {
        return userRepository.findByIsDeleted(true);
    }

    @Override
    public List<User> all() {
        return userRepository.findAll();
    }

    @Override
    public boolean isActif(Long id) {
        try {
            User user = userRepository.findByIdAndIsDeleted(id, false).orElseThrow();

            return true;

        } catch (Exception e) {
            return false;
        }
        
    }

    @Override
    public User getById(Long id) throws NotFoundException {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException());
    }

    @Override
    public User getDeletedById(Long id, boolean deleted) throws NotFoundException {
        return userRepository.findByIdAndIsDeleted(id, deleted).orElseThrow(() -> new NotFoundException());
    }

    @Override
    public User updateUser(Long id, RegisterRequest userDto) throws NotFoundException {
        User userOld = userRepository.findById(id).orElseThrow(() -> new NotFoundException());
        Poste poste = posteRepository.findById(userDto.getPosteId()).get();
        ServicePoint servicePoint = servicePointRepository.findById(userDto.getServicePointId()).get();
        User user = User.builder()
                .id(userDto.getId())
                .firstandlastname(userDto.getFirstAndLastName())
                .email(userDto.getEmail())
                .additionalrole(Role.valueOf(userDto.getAdditionalRole()))
                .tel(userDto.getTel())
                .poste(poste)
                .isRa(userDto.isRa())
                .servicePoint(servicePoint)
                .build();
        if (userDto.getPassword() != null && !userDto.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(userDto.getPassword()));
            user.setTemporaryPassword(null);
        } else {
            user.setPassword(userOld.getPassword());
            user.setTemporaryPassword(userOld.getTemporaryPassword());
        }

        user.setUpdatedAt(LocalDateTime.now());
        user.setCreatedAt(userOld.getCreatedAt());
        if (userOld.getCode() == null || userOld.getCode() == "") {
            String code = "usr-" + UUID.randomUUID().toString().substring(0, 5);

            while (userRepository.findByCode(code).isPresent()) {
                code = "usr-" + UUID.randomUUID().toString().substring(0, 5);
            }
            user.setCode(code);
        } else {
            user.setCode(userOld.getCode());
        }

        // juste avant la sauvegarde
        if (user.isRa()) {
            Optional<User> existingRa = userRepository
                .findByServicePointAndIsRaTrue(user.getServicePoint());
            
            if (existingRa.isPresent() && !existingRa.get().getId().equals(user.getId())) {
                throw new IllegalArgumentException("Un RA existe déjà pour ce point de service.");
            }
        }

        user = userRepository.save(user);
        return user;
    }

    @Override
    public User deleteTempUser(Long id) throws NotFoundException {
        User userOld = userRepository.getReferenceById(id);
        if(isTheLastH12(userOld)){
            throw new NotFoundException();
        };
        
        userOld.setDeleted(true);
        userOld.setDeletedAt(LocalDateTime.now());
        userOld = userRepository.save(userOld);

        final User userForMail = userOld;
        // Envoi de mail en parallèle
        // CompletableFuture.runAsync(() -> {
            try {
                //envoi de mail au user
                String message = """
                    <html>
                        <body style="font-family: Arial, sans-serif; background-color: #f7f7f7; padding: 20px;">
                            <div style="max-width: 600px; margin: auto; background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); padding: 20px;">
                            
                            <h2 style="color: #004080; text-align: center;">Désactivation de votre compte - GPR</h2>
                            
                            <p>Bonjour <strong>%s</strong>,</p>
                            
                            <p>
                                Votre compte sur la plateforme de gestion des plaintes et réclamations (<strong>GPR</strong>) a été désactivé.
                            </p>
                            
                            <p>
                                Vous n’avez désormais plus accès aux fonctionnalités de la plateforme. 
                                Si vous pensez qu’il s’agit d’une erreur ou souhaitez réactiver votre compte, veuillez contacter l’administrateur.
                            </p>
                            
                            <p style="margin-top: 30px;">Cordialement,<br>L’équipe GPR</p>

                            <p style="font-size: 12px; color: gray; text-align: center; margin-top: 30px;">
                                Cet email a été généré automatiquement. Merci de ne pas y répondre.
                            </p>
                            </div>
                        </body>
                    </html>
                    """.formatted(userForMail.getFirstandlastname());

                mailService.sendMail(userForMail.getEmail(),"Désactivation de compte",message,null);

                                        
                Log successLog = Log.builder()
                    .libelle("Mail notification désactivation compte")
                    .content("Success mail notification désactivation compte")
                    .createdAt(LocalDateTime.now())
                    .type(LogType.INFO)
                    .userId(0L)
                    .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                    .target(LogTarget.APP)
                    .build();

                logServiceImpl.saveLog(successLog);                                 
            } catch (Exception e) {
                if (e != null) {
                    Log log2 = Log
                            .builder()
                            .libelle("Echec mail notification désactivation compte")
                            .content(e.getMessage())
                            .createdAt(LocalDateTime.now())
                            .type(LogType.ERROR)
                            .userId(0L)
                            .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                            .target(LogTarget.APP)
                            .build();

                    logServiceImpl.saveLog(log2);
                }
            }
        // });

        return userOld;
    }

    @Override
    public User enabledUser(Long id) throws NotFoundException {
        User userOld = userRepository.getReferenceById(id);
        // Une demande d'inscription en attente ne compte pas dans le quota de la licence : elle le prend à sa validation.
        boolean validationDemande = userOld.isRattached() && userOld.isDeleted();
        int maxUsers = 0;
        long comptesAvant = 0;
        if (validationDemande) {
            maxUsers = getMaxUsersFromLicense();
            comptesAvant = userRepository.countComptesLicence();
            if (maxUsers > 0 && comptesAvant >= maxUsers) {
                throw new IllegalStateException("Nombre maximum de comptes atteint (" + maxUsers + "). Contactez SICMA pour augmenter cette limite.");
            }
        }
        userOld.setDeleted(false);
        userOld.setDeletedAt(LocalDateTime.now());
        // Une fois validée, la demande devient un compte ordinaire (une désactivation future ne la refera pas passer « en attente »).
        userOld.setRattached(false);
        userOld = userRepository.save(userOld);
        if (validationDemande) {
            notifyUserQuotaIfCrossed(comptesAvant, maxUsers);
        }

        final User userForMail = userOld;
        String statusText;

        if (validationDemande) {
            statusText = "validé";
        } else{
            statusText = "réactivé";
        } 
        // Envoi de mail en parallèle
        // // CompletableFuture.runAsync(() -> {
            try {
                //envoi de mail au user
                String message = """
                    <html>
                        <body style="font-family: Arial, sans-serif; background-color: #f7f7f7; padding: 20px;">
                            <div style="max-width: 600px; margin: auto; background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); padding: 20px;">
                            
                            <h2 style="color: #004080; text-align: center;">Activation de votre compte - GPR</h2>
                            
                            <p>Bonjour <strong>%s</strong>,</p>
                            
                            <p>
                                Votre compte sur la plateforme de gestion des plaintes et réclamations (<strong>GPR</strong>) a été %s avec succès.
                            </p>
                            
                            <p>
                                Vous pouvez désormais vous connecter et accéder à toutes les fonctionnalités disponibles.
                            </p>
                            
                            <p style="margin-top: 30px;">Cordialement,<br>L’équipe GPR</p>

                            <p style="font-size: 12px; color: gray; text-align: center; margin-top: 30px;">
                                Cet email a été généré automatiquement. Merci de ne pas y répondre.
                            </p>
                            </div>
                        </body>
                    </html>
                    """.formatted(userForMail.getFirstandlastname(),statusText);

                mailService.sendMail(userForMail.getEmail(),"Validation de compte",message,null);

                                        
                Log successLog = Log.builder()
                    .libelle("Mail notification validation compte")
                    .content("Success mail notification validation compte")
                    .createdAt(LocalDateTime.now())
                    .type(LogType.INFO)
                    .userId(0L)
                    .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                    .target(LogTarget.APP)
                    .build();

                logServiceImpl.saveLog(successLog);                                 
            } catch (Exception e) {
                if (e != null) {
                    Log log2 = Log
                            .builder()
                            .libelle("Echec mail notification création compte")
                            .content(e.getMessage())
                            .createdAt(LocalDateTime.now())
                            .type(LogType.ERROR)
                            .userId(0L)
                            .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                            .target(LogTarget.APP)
                            .build();

                    logServiceImpl.saveLog(log2);
                }
            }
        // // });

        return userOld;
    }

    public boolean isTheLastH12(User user){
        // List<User> users = userRepository.fin
        // List<
        // Un compte désactivé n'est déjà plus compté parmi les comptes actifs : il ne peut pas être « le dernier »
        if (user.isDeleted()) {
            return false;
        }
        if(user.getPoste().getHabilitations().contains(Habilitation.H12.name())){
            List<Poste> postes = posteRepository.findByHabilitationsContaining(Habilitation.H12.name());
            int numbreUser = 0;
            for (Poste poste : postes) {
                
                numbreUser = numbreUser+ userRepository.findByPosteAndIsDeleted(poste, false).size();
            }
            if(numbreUser <=1){
                return true;
            }
        }
            return false;
    }
    public boolean isTheLastH12(Long id){
        try {
            
       
        User user = userRepository.findById(id).orElseThrow();
        if(user.getPoste().getHabilitations().contains(Habilitation.H12.name())){
            List<Poste> postes = posteRepository.findByHabilitationsContaining(Habilitation.H12.name());
            int numbreUser = 0;
            for (Poste poste : postes) {
                numbreUser = numbreUser+ poste.getUsers().size();
            }

            if(numbreUser <=1){
                return true;
            }

        }
            return false;

        } catch (Exception e) {
            return false;
        }
    }

    public void checkSingleRaPerServicePoint(Long userId, RegisterRequest request) {
        System.out.println("requets : "+request.isRa()+ " lol ="+request.getAdditionalRole());
        // Vérification du rôle additionnel et du flag isRa
        if (request.isRa() && request.getAdditionalRole() != null && !request.getAdditionalRole().isEmpty()) {
            Role role = null;
            try {
                role = Role.valueOf(request.getAdditionalRole());
            } catch (IllegalArgumentException e) {
                // Si la valeur du rôle n’existe pas dans l’enum, on ignore simplement
            }

            if (role != null && (role == Role.PILOTE || role == Role.DE)) {
                throw new IllegalArgumentException("Un utilisateur RA ne peut pas avoir le rôle additionnel PILOTE ou DE.");
            }
        }


        // Un poste qui a l'habilitation H6 (affecter les plaintes) ne peut pas être RA (gérant).
        if (request.isRa() && request.getPosteId() != null) {
            posteRepository.findById(request.getPosteId()).ifPresent(poste -> {
                String habs = poste.getHabilitations() == null ? "" : poste.getHabilitations();
                boolean aH6 = java.util.Arrays.stream(habs.split(",")).map(String::trim).anyMatch("H6"::equals);
                if (aH6) {
                    throw new IllegalArgumentException("Un utilisateur dont le poste a l'habilitation H6 ne peut pas être RA (gérant).");
                }
            });
        }

        // Vérification de l'unicité du RA pour le point de service
        if (request.isRa() && request.getServicePointId() != null) {
            ServicePoint sp = servicePointRepository.findById(request.getServicePointId())
                    .orElseThrow(() -> new IllegalArgumentException("Point de service non trouvé"));

            Optional<User> existingRa = userRepository.findByServicePointAndIsRaTrue(sp);

            if (existingRa.isPresent()) {
                // Si on met à jour un utilisateur différent du RA existant → erreur
                if (userId == null || !existingRa.get().getId().equals(userId)) {
                    throw new IllegalArgumentException("Un RA existe déjà pour ce point de service.");
                }
            }
        }
    }



    @Override
    public void deleteUser(User user) throws Exception {
        final User userForMail = user; 

        if (!user.getPoste().getHabilitations().contains("H12")) {
            try {
                if (user.isRattached() && user.isDeleted()) {
                    // Envoi du mail de rejet
                    // CompletableFuture.runAsync(() -> {
                        try {
                            String messageUserRejete = """
                            <html>
                            <body style="font-family: Arial, sans-serif; background-color: #f7f7f7; padding: 20px;">
                                <div style="max-width: 600px; margin: auto; background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); padding: 20px;">
                                
                                <h2 style="color: #004080; text-align: center;">Rejet de votre compte - GPR</h2>
                                
                                <p>Bonjour <strong>%s</strong>,</p>
                                
                                <p>
                                    Nous vous informons que votre compte sur <strong>GPR</strong> a été <strong>rejeté</strong> et n'a pas été validé.
                                </p>
                                
                                <p>
                                    Si vous pensez que cette action a été effectuée par erreur ou si vous avez des questions, n'hésitez pas à contacter votre administrateur.
                                </p>
                                
                                <p style="margin-top: 25px; color: #cc0000; font-size: 0.9em;">
                                    ⚠️ Ce message est confidentiel. Merci de ne pas le divulguer.
                                </p>
                                
                                <p style="margin-top: 30px;">Cordialement,<br>L’équipe GPR</p>

                                <p style="font-size: 12px; color: gray; text-align: center; margin-top: 30px;">
                                    Cet email a été généré automatiquement. Merci de ne pas y répondre.
                                </p>

                                </div>
                            </body>
                            </html>
                            """.formatted(userForMail.getFirstandlastname());

                            mailService.sendMail(userForMail.getEmail(),"Rejet de compte sur GPR",messageUserRejete,null);

                            Log successLog = Log.builder()
                                .libelle("Mail notification Rejet compte")
                                .content("Success mail notification rejet compte")
                                .createdAt(LocalDateTime.now())
                                .type(LogType.INFO)
                                .userId(0L)
                                .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                                .target(LogTarget.APP)
                                .build();

                            logServiceImpl.saveLog(successLog);                            
                        } catch (Exception e) {
                                if (e != null) {
                                    Log log2 = Log
                                        .builder()
                                        .libelle("Echec mail notification création compte")
                                        .content(e.getMessage())
                                        .createdAt(LocalDateTime.now())
                                        .type(LogType.ERROR)
                                        .userId(0L)
                                        .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                                        .target(LogTarget.APP)
                                        .build();
            
                                    logServiceImpl.saveLog(log2);
                                }
                            }
                    // });
                } else {
                    // Envoi du mail
                    // CompletableFuture.runAsync(() -> {
                        try {
                            String messageCompteSupprime = """
                            <html>
                            <body style="font-family: Arial, sans-serif; background-color: #f7f7f7; padding: 20px;">
                                <div style="max-width: 600px; margin: auto; background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); padding: 20px;">

                                <h2 style="color: #004080; text-align: center;">Suppression de votre compte - GPR</h2>

                                <p>Bonjour <strong>%s</strong>,</p>

                                <p>
                                    Nous vous informons que votre compte sur <strong>GPR</strong> a été supprimé.
                                </p>

                                <p>
                                    Si vous pensez que cette action a été effectuée par erreur ou si vous avez des questions, n'hésitez pas à contacter votre administrateur.
                                </p>

                                <p style="margin-top: 25px; color: #cc0000; font-size: 0.9em;">
                                    ⚠️ Ce message est confidentiel. Merci de ne pas le divulguer.
                                </p>

                                <p style="margin-top: 30px;">Cordialement,<br>L’équipe GPR</p>

                                <p style="font-size: 12px; color: gray; text-align: center; margin-top: 30px;">
                                    Cet email a été généré automatiquement. Merci de ne pas y répondre.
                                </p>

                                </div>
                            </body>
                            </html>
                            """.formatted(userForMail.getFirstandlastname());

                            mailService.sendMail(user.getEmail(),"Suppression de compte sur GPR",messageCompteSupprime,null);

                    
                            Log successLog = Log.builder()
                                .libelle("Mail notification suppression compte")
                                .content("Success mail notification suppression compte")
                                .createdAt(LocalDateTime.now())
                                .type(LogType.INFO)
                                .userId(0L)
                                .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                                .target(LogTarget.APP)
                                .build();

                            logServiceImpl.saveLog(successLog);    
                        } catch (Exception e) {
                            if (e != null) {
                                Log log2 = Log
                                    .builder()
                                    .libelle("Echec mail notification création compte")
                                    .content(e.getMessage())
                                    .createdAt(LocalDateTime.now())
                                    .type(LogType.ERROR)
                                    .userId(0L)
                                    .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                                    .target(LogTarget.APP)
                                    .build();
        
                                logServiceImpl.saveLog(log2);
                            }
                        }
                    // });
                }             

                userRepository.delete(user);
            } catch (Exception e) {
                throw new Exception(
                "Impossible de supprimer cet utilisateur car il intervient dans plusieurs opérations.");
            }
        } else {
            List<User> users = userRepository.findAll();
            boolean existAnotherAdmin = false;
            for (User userL : users) {
                if (userL != user && userL.getPoste().getHabilitations().contains("H12")) {
                    existAnotherAdmin = true;
                    break;
                }
            }

            if (existAnotherAdmin) {
                try {
                    if (user.isRattached() && user.isDeleted()) {
                        // Envoi du mail de rejet
                        // CompletableFuture.runAsync(() -> {
                            try {
                               String messageUserRejete = """
                                <html>
                                <body style="font-family: Arial, sans-serif; background-color: #f7f7f7; padding: 20px;">
                                    <div style="max-width: 600px; margin: auto; background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); padding: 20px;">

                                    <h2 style="color: #004080; text-align: center;">Rejet de votre compte - GPR</h2>

                                    <p>Bonjour <strong>%s</strong>,</p>

                                    <p>
                                        Nous vous informons que votre compte sur <strong>GPR</strong> a été <strong style="color: #cc0000;">rejeté</strong> et n'a pas été validé.
                                    </p>

                                    <p>
                                        Si vous pensez que cette action a été effectuée par erreur ou si vous avez des questions, n'hésitez pas à contacter votre administrateur.
                                    </p>

                                    <p style="margin-top: 25px; color: #cc0000; font-size: 0.9em;">
                                        ⚠️ Ce message est confidentiel. Merci de ne pas le divulguer.
                                    </p>

                                    <p style="margin-top: 30px;">Cordialement,<br>L’équipe GPR</p>

                                    <p style="font-size: 12px; color: gray; text-align: center; margin-top: 30px;">
                                        Cet email a été généré automatiquement. Merci de ne pas y répondre.
                                    </p>

                                    </div>
                                </body>
                                </html>
                                """.formatted(userForMail.getFirstandlastname());

                                mailService.sendMail(userForMail.getEmail(),"Rejet de compte sur GPR",messageUserRejete,null);

                                Log successLog = Log.builder()
                                    .libelle("Mail notification Rejet compte")
                                    .content("Success mail notification rejet compte")
                                    .createdAt(LocalDateTime.now())
                                    .type(LogType.INFO)
                                    .userId(0L)
                                    .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                                    .target(LogTarget.APP)
                                    .build();

                                logServiceImpl.saveLog(successLog);                            
                            } catch (Exception e) {
                                    if (e != null) {
                                        Log log2 = Log
                                            .builder()
                                            .libelle("Echec mail notification création compte")
                                            .content(e.getMessage())
                                            .createdAt(LocalDateTime.now())
                                            .type(LogType.ERROR)
                                            .userId(0L)
                                            .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                                            .target(LogTarget.APP)
                                            .build();
                
                                        logServiceImpl.saveLog(log2);
                                    }
                                }
                        // });
                    } else {
                        // Envoi du mail
                        // CompletableFuture.runAsync(() -> {
                            try {
                                String message = """
                                <html>
                                <body style="font-family: Arial, sans-serif; background-color: #f7f7f7; padding: 20px;">
                                    <div style="max-width: 600px; margin: auto; background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0,0,0,0.1); padding: 20px;">

                                    <h2 style="color: #004080; text-align: center;">Suppression de votre compte - GPR</h2>

                                    <p>Bonjour <strong>%s</strong>,</p>

                                    <p>
                                        Nous vous informons que votre compte sur <strong>GPR</strong> a été supprimé.
                                    </p>

                                    <p>
                                        Si vous pensez que cette action a été effectuée par erreur ou si vous avez des questions, n'hésitez pas à contacter votre administrateur.
                                    </p>

                                    <p style="margin-top: 25px; color: #cc0000; font-size: 0.9em;">
                                        ⚠️ Ce message est confidentiel. Merci de ne pas le divulguer.
                                    </p>

                                    <p style="margin-top: 30px;">Cordialement,<br>L’équipe GPR</p>

                                    <p style="font-size: 12px; color: gray; text-align: center; margin-top: 30px;">
                                        Cet email a été généré automatiquement. Merci de ne pas y répondre.
                                    </p>

                                    </div>
                                </body>
                                </html>
                                """.formatted(userForMail.getFirstandlastname());

                                mailService.sendMail(user.getEmail(),"Suppression de compte sur GPR",message,null);

                    
                        
                                Log successLog = Log.builder()
                                    .libelle("Mail notification suppression compte")
                                    .content("Success mail notification suppression compte")
                                    .createdAt(LocalDateTime.now())
                                    .type(LogType.INFO)
                                    .userId(0L)
                                    .userIpAddress(Utils.getClientIpAddress(httpServletRequest))
                                    .target(LogTarget.APP)
                                    .build();

                                logServiceImpl.saveLog(successLog);    
                            } catch (Exception e) {
                                if (e != null) {
                                    Log log2 = Log
                                        .builder()
                                        .libelle("Echec mail notification création compte")
                                        .content(e.getMessage())
                                        .createdAt(LocalDateTime.now())
                                        .type(LogType.ERROR)
                                        .userId(0L)
                                        .userIpAddress(null)
                                        .target(LogTarget.APP)
                                        .build();
            
                                    logServiceImpl.saveLog(log2);
                                }
                            }
                        // });
                    }             

                    userRepository.delete(user);
                } catch (Exception e) {
                    throw new Exception(
                            "Impossible de supprimer cet utilisateur car il intervient dans plusieurs opérations.");
                }
            } else {
                throw new Exception(
                        "Impossible de supprimer cet utilisateur car il est le seul en mesure de configurer l'outil.");
            }
        }

    }

    @Override
    public List<User> getUsersByRoles(List<Role> roles) {
        return userRepository.findByAdditionalroleInAndIsDeleted(roles, false);
    }

    @Override
    public User getByEmail(String email) throws Exception {
        return userRepository.findByEmailAndIsDeleted(email,false).orElseThrow(() -> new Exception("Utilisateur introuvable"));
    }

    @Override
    public void updateTheme(ThemeRequest request) throws Exception {
        User user = userRepository.findById(request.getId())
                .orElseThrow(() -> new Exception("Utilisateur introuvable"));
        user.setSidebarColor(request.getSidebarColor());
        user.setTopbarColor(request.getTopbarColor());
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
    }

    @Override
    public void updateAccountUser(UpdateRequest request) throws Exception {
        User user = userRepository.findById(request.getId())
                .orElseThrow(() -> new Exception("Utilisateur introuvable"));

        user.setFirstandlastname(request.getFirstname());
        user.setEmail(request.getEmail());
        user.setTel(request.getPhone());

        user.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);

        // SecurityContextHolder.getContext().getAuthentication().setAuthenticated(false);

    }

    @Override
    public void updateAccountPwdUser(UpdatePwdRequest request) throws Exception {
        User user = userRepository.findById(request.getId())
                .orElseThrow(() -> new Exception("Utilisateur introuvable"));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new Exception("Ancien mot de passe invalide.");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setTemporaryPassword(null);

        user.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);

    }

    private List<AlertDto> alertClaimAndDenun(ClaimType type) {
        // SLA actif : un seul calcul de retard pour tous les écrans
        if (slaConfig.enabled()) {
            return slaAlertService.overdue(type);
        }

        List<ClaimStatus> lStatus = Arrays.asList(ClaimStatus.CLASSED, ClaimStatus.SATISFIED, ClaimStatus.UNSATISFIED,
                ClaimStatus.PARTIAL_SATISFIED, ClaimStatus.TEMP_SAVED);
        if (type == ClaimType.DENUNCIACION) {
            lStatus = Arrays.asList(ClaimStatus.CLASSED, ClaimStatus.SATISFIED, ClaimStatus.UNSATISFIED,
                    ClaimStatus.PARTIAL_SATISFIED, ClaimStatus.TEMP_SAVED, ClaimStatus.TREAT);
        }
        List<Claim> allClaims = claimRepository.findByTypeAndStatusNotIn(type, lStatus);
        boolean isOneSolutionMeasured = false;
        List<AlertDto> claimAlertDtos = new ArrayList<>();
        AlertDto alertDto = AlertDto.builder().build();
        // List<Claim> TmpallClaims = allClaims;
        for (Claim claim : allClaims) {
            // vérifier s'il y a au moins une solution ne pas prendre en compte

            if (!claim.getSolutions().isEmpty() && type == ClaimType.CLAIM) {
                for (Solution solution : claim.getSolutions()) {
                    if (solution.getSatisfactionMeasure() != null) {
                        // allClaims.remove(claim);
                        isOneSolutionMeasured = true;
                        break;
                    }
                }
            }
            if (!isOneSolutionMeasured) {
                LocalDateTime calculateDate = echeanceObjet.echeance(claim.getReceiptDateTime(), claim.getObjet().getProcessingTime());
                if (LocalDateTime.now().isAfter(calculateDate)) {
                    Long hoursRetard = calculateDate.until(LocalDateTime.now(), ChronoUnit.HOURS);
                    Long days = hoursRetard / 24;
                    Long hours = hoursRetard % 24;
                    alertDto = AlertDto
                            .builder()
                            .claimClient(type == ClaimType.DENUNCIACION ? null : claim.getClientFirstAndLastName())
                            .claimCodeClient(claim.getCodeClient())
                            .claimCode(claim.getCode())
                            .claimId(claim.getId())
                            .objetLibelle(claim.getObjet() != null ? claim.getObjet().getLibelle() : null)
                            .gravity(claim.getObjet() != null ? claim.getObjet().getRisqueLevel() : null)
                            .retardDay(days + " jr(s) " + hours + " heure(s)")
                            .retardDayNumber(days)
                            .declenchedDate(calculateDate)
                            .receiptDateTime(claim.getReceiptDateTime())
                            .status(claim.getStatus())
                            .type(type)
                            .servicePointLibelle(claim.getServicePoint() != null ? claim.getServicePoint().getLibelle() : null)
                            .build();
                    claimAlertDtos.add(alertDto);
                }
            }
        }

        return claimAlertDtos;
    }

    @Override
    public HashMap<String, Object> getDashboard(String email) {
        User currentUser = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable"));

        // Le directeur (DE) voit toutes les statistiques de l'institution, comme le pilote.
        boolean isPilote = Role.PILOTE.equals(currentUser.getAdditionalrole()) || Role.DE.equals(currentUser.getAdditionalrole());
        boolean isRA = currentUser.isRa();

        List<Claim> claims;
        List<Claim> denuns;
        List<Suggestion> suggestions;
        List<AlertDto> retardClaims;

        String scopeType = null;
        String scopeLabel = null;
        int subAgencesCount = 0;
        List<Map<String, Object>> agencesStats = null;
        List<Map<String, Object>> repartitionAgent = null;

        if (isPilote) {
            // Pilote → toutes les données (comportement actuel)
            claims = claimRepository.findByTypeAndIsDeletedFalseAndStatusNot(ClaimType.CLAIM, ClaimStatus.TEMP_SAVED);
            denuns = claimRepository.findByTypeAndIsDeletedFalseAndStatusNot(ClaimType.DENUNCIACION, ClaimStatus.TEMP_SAVED);
            suggestions = suggestionRepository.findByStatusNot(ClaimStatus.TEMP_SAVED);
            retardClaims = alertClaimAndDenun(ClaimType.CLAIM);
            retardClaims.addAll(alertClaimAndDenun(ClaimType.DENUNCIACION));

        } else if (isRA) {
            // RA → filtre par point de service (direction + agences rattachées si type DIRECTION)
            ServicePoint raServicePoint = currentUser.getServicePoint();
            List<ServicePoint> spList;
            boolean isDirection = ServicePointEnum.DIRECTION.equals(raServicePoint.getType());
            if (isDirection) {
                List<ServicePoint> subAgences = servicePointRepository.findByDirectionId(raServicePoint.getId());
                spList = new ArrayList<>();
                spList.add(raServicePoint);
                spList.addAll(subAgences);
                scopeType = "DIRECTION";
                subAgencesCount = subAgences.size();
            } else {
                spList = Collections.singletonList(raServicePoint);
                scopeType = "AGENCE";
            }
            scopeLabel = raServicePoint.getLibelle();

            claims = claimRepository.findByTypeAndIsDeletedFalseAndServicePointInAndStatusNot(ClaimType.CLAIM, spList, ClaimStatus.TEMP_SAVED);
            denuns = claimRepository.findByTypeAndIsDeletedFalseAndServicePointInAndStatusNot(ClaimType.DENUNCIACION, spList, ClaimStatus.TEMP_SAVED);
            suggestions = suggestionRepository.findByServiceIndexeInAndStatusNot(spList, ClaimStatus.TEMP_SAVED);

            List<Long> raSpIds = spList.stream().map(ServicePoint::getId).collect(Collectors.toList());
            List<Claim> claimsForAlert = claimRepository.findByTypeAndStatusNotIn(ClaimType.CLAIM,
                    Arrays.asList(ClaimStatus.CLASSED, ClaimStatus.SATISFIED, ClaimStatus.UNSATISFIED,
                            ClaimStatus.PARTIAL_SATISFIED, ClaimStatus.TEMP_SAVED))
                    .stream().filter(c -> c.getServicePoint() != null && raSpIds.contains(c.getServicePoint().getId()))
                    .collect(Collectors.toList());
            List<Claim> denunsForAlert = claimRepository.findByTypeAndStatusNotIn(ClaimType.DENUNCIACION,
                    Arrays.asList(ClaimStatus.CLASSED, ClaimStatus.SATISFIED, ClaimStatus.UNSATISFIED,
                            ClaimStatus.PARTIAL_SATISFIED, ClaimStatus.TEMP_SAVED, ClaimStatus.TREAT))
                    .stream().filter(c -> c.getServicePoint() != null && raSpIds.contains(c.getServicePoint().getId()))
                    .collect(Collectors.toList());
            retardClaims = computeAlerts(claimsForAlert, ClaimType.CLAIM);
            retardClaims.addAll(computeAlerts(denunsForAlert, ClaimType.DENUNCIACION));

            if (isDirection) {
                Set<Long> idsEnRetard = retardClaims.stream().map(AlertDto::getClaimId).filter(Objects::nonNull).collect(Collectors.toSet());
                agencesStats = new ArrayList<>();
                for (ServicePoint sp : spList) {
                    Long spId = sp.getId();
                    long spClaims        = claims.stream().filter(c -> c.getServicePoint() != null && c.getServicePoint().getId().equals(spId)).count();
                    long spClaimsTrait   = claims.stream().filter(c -> c.getServicePoint() != null && c.getServicePoint().getId().equals(spId) && ClaimStatus.TREAT.equals(c.getStatus())).count();
                    long spClaimsSatisf  = claims.stream().filter(c -> c.getServicePoint() != null && c.getServicePoint().getId().equals(spId) && ClaimStatus.SATISFIED.equals(c.getStatus())).count();
                    long spDenuns        = denuns.stream().filter(d -> d.getServicePoint() != null && d.getServicePoint().getId().equals(spId)).count();
                    long spDenunsTrait   = denuns.stream().filter(d -> d.getServicePoint() != null && d.getServicePoint().getId().equals(spId) && ClaimStatus.TREAT.equals(d.getStatus())).count();
                    long spSuggests      = suggestions.stream().filter(s -> s.getServiceIndexe() != null && s.getServiceIndexe().getId().equals(spId)).count();
                    long spSuggestsTrait = suggestions.stream().filter(s -> s.getServiceIndexe() != null && s.getServiceIndexe().getId().equals(spId) && ClaimStatus.TREAT.equals(s.getStatus())).count();
                    // Seuls les dossiers réellement en retard (liste retardClaims, celle de la carte « En retard de traitement ») :
                    // avant, la colonne comptait tous les dossiers non clôturés de l'agence.
                    long spRetard        = claimsForAlert.stream().filter(c -> c.getServicePoint() != null && c.getServicePoint().getId().equals(spId) && idsEnRetard.contains(c.getId())).count()
                                        + denunsForAlert.stream().filter(d -> d.getServicePoint() != null && d.getServicePoint().getId().equals(spId) && idsEnRetard.contains(d.getId())).count();
                    Map<String, Object> stat = new HashMap<>();
                    stat.put("agenceLabel",     sp.getLibelle());
                    stat.put("claims",          spClaims);
                    stat.put("claimsTrait",     spClaimsTrait);
                    stat.put("claimsSatisfait", spClaimsSatisf);
                    stat.put("denuns",          spDenuns);
                    stat.put("denunsTrait",     spDenunsTrait);
                    stat.put("suggests",        spSuggests);
                    stat.put("suggestsTrait",   spSuggestsTrait);
                    stat.put("retard",          spRetard);
                    agencesStats.add(stat);
                }
            }

        } else {
            // User simple → ce qu'il a fait lui-même : dossiers qu'il a saisis ou qui lui sont affectés, quelle que soit
            // l'agence du dossier (avant, seuls ceux de sa propre agence comptaient : un agent qui saisit pour d'autres agences voyait 0).
            Long userId = currentUser.getId();
            ServicePoint userSp = currentUser.getServicePoint();

            List<Claim> allClaims = claimRepository.findByTypeAndIsDeletedFalseAndStatusNot(ClaimType.CLAIM, ClaimStatus.TEMP_SAVED);
            List<Claim> allDenuns = claimRepository.findByTypeAndIsDeletedFalseAndStatusNot(ClaimType.DENUNCIACION, ClaimStatus.TEMP_SAVED);
            List<Suggestion> allSuggestions = suggestionRepository.findByStatusNot(ClaimStatus.TEMP_SAVED);

            claims = allClaims.stream()
                    .filter(c -> ((c.getCollector() != null && c.getCollector().getId().equals(userId))
                               || (c.getTreatmentAffectedTo() != null && c.getTreatmentAffectedTo().getId().equals(userId))))
                    .collect(Collectors.toList());
            denuns = allDenuns.stream()
                    .filter(d -> ((d.getCollector() != null && d.getCollector().getId().equals(userId))
                               || (d.getTreatmentAffectedTo() != null && d.getTreatmentAffectedTo().getId().equals(userId))))
                    .collect(Collectors.toList());
            suggestions = allSuggestions.stream()
                    .filter(s -> (s.getCollecteur() != null && s.getCollecteur().getId().equals(userId)))
                    .collect(Collectors.toList());

            List<Claim> claimsForAlert = claimRepository.findByTypeAndStatusNotIn(ClaimType.CLAIM,
                    Arrays.asList(ClaimStatus.CLASSED, ClaimStatus.SATISFIED, ClaimStatus.UNSATISFIED,
                            ClaimStatus.PARTIAL_SATISFIED, ClaimStatus.TEMP_SAVED))
                    .stream().filter(c -> !c.isDeleted() && ((c.getCollector() != null && c.getCollector().getId().equals(userId))
                                       || (c.getTreatmentAffectedTo() != null && c.getTreatmentAffectedTo().getId().equals(userId))))
                    .collect(Collectors.toList());
            List<Claim> denunsForAlert = claimRepository.findByTypeAndStatusNotIn(ClaimType.DENUNCIACION,
                    Arrays.asList(ClaimStatus.CLASSED, ClaimStatus.SATISFIED, ClaimStatus.UNSATISFIED,
                            ClaimStatus.PARTIAL_SATISFIED, ClaimStatus.TEMP_SAVED, ClaimStatus.TREAT))
                    .stream().filter(d -> !d.isDeleted() && ((d.getCollector() != null && d.getCollector().getId().equals(userId))
                                       || (d.getTreatmentAffectedTo() != null && d.getTreatmentAffectedTo().getId().equals(userId))))
                    .collect(Collectors.toList());
            retardClaims = computeAlerts(claimsForAlert, ClaimType.CLAIM);
            retardClaims.addAll(computeAlerts(denunsForAlert, ClaimType.DENUNCIACION));

            if (userSp != null) {
                scopeType = "AGENCE";
                scopeLabel = userSp.getLibelle();
            }

            // Détail par agence des dossiers de l'agent : il peut en avoir enregistré pour d'autres agences que la sienne.
            Map<Long, Map<String, Object>> parAgence = new LinkedHashMap<>();
            java.util.function.BiConsumer<ServicePoint, String> compter = (sp, cle) -> {
                Long id = sp != null ? sp.getId() : 0L;
                Map<String, Object> ligne = parAgence.computeIfAbsent(id, k -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("agence", sp != null ? sp.getLibelle() : "Sans agence");
                    m.put("agenceActuelle", sp != null && userSp != null && sp.getId().equals(userSp.getId()));
                    m.put("reclamations", 0L);
                    m.put("denonciations", 0L);
                    m.put("suggestions", 0L);
                    return m;
                });
                ligne.put(cle, (Long) ligne.get(cle) + 1);
            };
            claims.forEach(c -> compter.accept(c.getServicePoint(), "reclamations"));
            denuns.forEach(d -> compter.accept(d.getServicePoint(), "denonciations"));
            suggestions.forEach(s -> compter.accept(s.getServiceIndexe(), "suggestions"));
            if (userSp != null && !parAgence.containsKey(userSp.getId())) {
                // L'agence actuelle apparaît toujours, même sans dossier, pour la distinguer des autres agences.
                Map<String, Object> m = new HashMap<>();
                m.put("agence", userSp.getLibelle());
                m.put("agenceActuelle", true);
                m.put("reclamations", 0L);
                m.put("denonciations", 0L);
                m.put("suggestions", 0L);
                parAgence.put(userSp.getId(), m);
            }
            List<Map<String, Object>> repartition = new ArrayList<>(parAgence.values());
            repartition.sort(Comparator.comparing((Map<String, Object> m) -> !(Boolean) m.get("agenceActuelle"))
                    .thenComparing(m -> -((Long) m.get("reclamations") + (Long) m.get("denonciations") + (Long) m.get("suggestions"))));
            repartitionAgent = repartition;
        }

        // ── Calcul des KPI communs à partir des listes filtrées ──
        List<ClaimStatus> treatClaimStatus = Arrays.asList(ClaimStatus.TREAT, ClaimStatus.SATISFIED,
                ClaimStatus.UNSATISFIED, ClaimStatus.CLASSED, ClaimStatus.LITIGATION, ClaimStatus.PARTIAL_SATISFIED);

        HashMap<String, Object> dashboard = new HashMap<>();
        dashboard.put("claims", claims.size());
        dashboard.put("denuns", denuns.size());
        dashboard.put("suggest", suggestions.size());
        dashboard.put("claimsAffected", 0);
        dashboard.put("claimsTreat", 0);
        dashboard.put("plainteSuggest", claims.size() + denuns.size() + suggestions.size());

        int value = 0;
        for (Claim claim : claims) {
            if (claim.getStatus().equals(ClaimStatus.AFFECTED)) {
                value = (int) dashboard.get("claimsAffected");
                dashboard.replace("claimsAffected", value + 1);
            } else if (treatClaimStatus.contains(claim.getStatus())) {
                value = (int) dashboard.get("claimsTreat");
                dashboard.replace("claimsTreat", value + 1);
            }
        }

        // Valeurs lues par le tableau de bord, sur tous les dossiers du périmètre (réclamations, dénonciations, suggestions).
        List<ClaimStatus> tousStatuts = new ArrayList<>();
        claims.forEach(c -> tousStatuts.add(c.getStatus()));
        denuns.forEach(d -> tousStatuts.add(d.getStatus()));
        suggestions.forEach(s -> tousStatuts.add(s.getStatus()));
        Map<String, Long> dossiersParStatut = tousStatuts.stream().filter(Objects::nonNull)
                .collect(Collectors.groupingBy(Enum::name, LinkedHashMap::new, Collectors.counting()));
        dashboard.put("dossiersParStatut", dossiersParStatut);
        dashboard.put("totalAffected", tousStatuts.stream().filter(s -> s == ClaimStatus.AFFECTED).count());
        dashboard.put("totalTreat", tousStatuts.stream().filter(treatClaimStatus::contains).count());
        // Réclamations traitées dont la satisfaction du client n'a pas encore été mesurée
        dashboard.put("claimsAwaitingMeasure", claims.stream().filter(c -> c.getStatus() == ClaimStatus.TREAT).count());

        // Taux de satisfaction
        List<ClaimStatus> allSatisfaction = Arrays.asList(ClaimStatus.SATISFIED, ClaimStatus.UNSATISFIED,
                ClaimStatus.PARTIAL_SATISFIED, ClaimStatus.CLASSED, ClaimStatus.LITIGATION);
        long claimsSatisfied = claims.stream().filter(c -> c.getStatus().equals(ClaimStatus.SATISFIED)).count();
        long claimsForSatisfaction = claims.stream().filter(c -> allSatisfaction.contains(c.getStatus())).count();

        String tauxSatisfactionFormate;
        if (claimsSatisfied == 0) {
            tauxSatisfactionFormate = "0";
        } else {
            // Point décimal quelle que soit la langue du serveur : la page lit ce texte comme un nombre (« 23,08 » donnait 0 %).
            DecimalFormat df = new DecimalFormat("#.00", DecimalFormatSymbols.getInstance(Locale.ROOT));
            tauxSatisfactionFormate = df.format(Utils.percentCalculator(claimsSatisfied, claimsForSatisfaction));
        }
        dashboard.put("tauxSatisfaction", tauxSatisfactionFormate);

        dashboard.put("claimDenunRetard", retardClaims);
        dashboard.put("TotalclaimDenunRetard", retardClaims.size());

        if (scopeType != null) {
            dashboard.put("scopeType", scopeType);
            dashboard.put("scopeLabel", scopeLabel);
            if ("DIRECTION".equals(scopeType)) {
                dashboard.put("subAgencesCount", subAgencesCount);
            }
        }

        if (agencesStats != null) {
            dashboard.put("agencesStats", agencesStats);
        }
        if (repartitionAgent != null) {
            dashboard.put("repartitionAgent", repartitionAgent);
        }

        // Quota de comptes utilisateurs (licence) - alimente la bannière d'alerte 80% du dashboard admin
        int maxUsers = getMaxUsersFromLicense();
        long currentUsers = userRepository.countComptesLicence();
        dashboard.put("userQuotaTotal", maxUsers);
        dashboard.put("userQuotaUsed", currentUsers);
        dashboard.put("userQuotaPct", maxUsers > 0 ? Math.round((currentUsers * 100.0) / maxUsers) : 0);

        return dashboard;
    }

    private List<AlertDto> computeAlerts(List<Claim> claims, ClaimType type) {
        // SLA actif : on garde, parmi ces plaintes, celles que le moteur déclare en retard
        if (slaConfig.enabled()) {
            java.util.Set<Long> ids = claims.stream().map(Claim::getId).collect(java.util.stream.Collectors.toSet());
            return slaAlertService.overdue(type).stream().filter(a -> ids.contains(a.getClaimId()))
                    .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        }
        List<AlertDto> alertDtos = new ArrayList<>();
        for (Claim claim : claims) {
            boolean isOneSolutionMeasured = false;
            if (!claim.getSolutions().isEmpty() && type == ClaimType.CLAIM) {
                for (Solution solution : claim.getSolutions()) {
                    if (solution.getSatisfactionMeasure() != null) {
                        isOneSolutionMeasured = true;
                        break;
                    }
                }
            }
            if (!isOneSolutionMeasured) {
                LocalDateTime calculateDate = echeanceObjet.echeance(claim.getReceiptDateTime(), claim.getObjet().getProcessingTime());
                if (LocalDateTime.now().isAfter(calculateDate)) {
                    Long hoursRetard = calculateDate.until(LocalDateTime.now(), ChronoUnit.HOURS);
                    Long days = hoursRetard / 24;
                    Long hours = hoursRetard % 24;
                    alertDtos.add(AlertDto.builder()
                            .claimClient(type == ClaimType.DENUNCIACION ? null : claim.getClientFirstAndLastName())
                            .claimCodeClient(claim.getCodeClient())
                            .claimCode(claim.getCode())
                            .claimId(claim.getId())
                            .objetLibelle(claim.getObjet() != null ? claim.getObjet().getLibelle() : null)
                            .gravity(claim.getObjet() != null ? claim.getObjet().getRisqueLevel() : null)
                            .retardDay(days + " jr(s) " + hours + " heure(s)")
                            .retardDayNumber(days)
                            .declenchedDate(calculateDate)
                            .receiptDateTime(claim.getReceiptDateTime())
                            .status(claim.getStatus())
                            .type(type)
                            .servicePointLibelle(claim.getServicePoint() != null ? claim.getServicePoint().getLibelle() : null)
                            .build());
                }
            }
        }
        return alertDtos;
    }

    @Override
    public List<User> getEmailReceivers() {
        return userRepository.findByIsEmailReceiverAndIsDeleted(true, false);
    }

    @Override
    public User addEmailReceivers(AddEmailReceiver choosedIds) throws Exception {
        if (choosedIds.getPoste().equals("RA")) {
            User user = userRepository.findById(choosedIds.getIds())
                    .orElseThrow(() -> new Exception("Utilisateur sélectionné introuvable"));
            // Même règle qu'à la création d'un compte : un poste avec l'habilitation H6 ne peut pas être RA
            String habs = user.getPoste() != null && user.getPoste().getHabilitations() != null ? user.getPoste().getHabilitations() : "";
            if (java.util.Arrays.stream(habs.split(",")).map(String::trim).anyMatch("H6"::equals)) {
                throw new Exception("Un utilisateur dont le poste a l'habilitation H6 ne peut pas être RA (gérant).");
            }
            // verification existence d'un ancien RA pour le point de service de l'user
            Optional<User> existingRa = userRepository.findByIsEmailReceiverAndIsRaAndServicePoint(true, true,
                    user.getServicePoint());
            if (!existingRa.isPresent()) {
                user.setEmailReceiver(true);
                user.setRa(true);
                user.setCoodonateur(false);
                user.setTitre(choosedIds.getPoste());
                user = userRepository.save(user);
                return user;
            } else {
                throw new Exception(
                        "Un RA a déjà été selectionné pour le point de service " + user.getServicePoint().getLibelle());
            }

        } else if (choosedIds.getPoste().equals("COORDONNATEUR")) {
            User user = userRepository.findById(choosedIds.getIds())
                    .orElseThrow(() -> new Exception("Utilisateur sélectionné introuvable"));
            user.setEmailReceiver(true);
            user.setRa(false);
            user.setCoodonateur(true);
            user.setTitre(choosedIds.getPoste());
            user = userRepository.save(user);
            return user;
        } else {
            // DE, PILOTE, AUTRE, etc
            User user = userRepository.findById(choosedIds.getIds())
                    .orElseThrow(() -> new Exception("Utilisateur sélectionné introuvable"));
            user.setEmailReceiver(true);
            user.setRa(false);
            user.setCoodonateur(false);
            user.setTitre(choosedIds.getPoste());
            user = userRepository.save(user);
            return user;
        }

    }

    @Override
    public void removeEmailReceiver(Long id) throws Exception {
        User user = userRepository.findById(id).orElseThrow(() -> new Exception("Utilisateur sélectionné introuvable"));
        user.setEmailReceiver(false);
        user.setRa(false);
        user.setCoodonateur(false);
        user = userRepository.save(user);
    }

    @Override
    public List<User> getEmailReceiversForNotif(ServicePoint servicePointIndexe) {
        List<User> emailReceivers = this.getEmailReceivers();
        List<User> receivers = new ArrayList<>();

        for (User user : emailReceivers) {
            if (user.isRa() && user.getServicePoint().getId() == servicePointIndexe.getId()) {
                receivers.add(user);
            } else if (!user.isRa()) {
                receivers.add(user);
            }
        }
        System.err.println(receivers);
        return receivers;
    }

    public List<User> getUsersByServicePoint(ServicePoint servicePoint) {
        return userRepository.findByServicePoint(servicePoint);
    }

    public User findRaByServicePoint(Long servicePoint) {
        return userRepository.findRaByServicePointId(servicePoint)
                .orElse(null);  // Retourne null si aucun RA n'est trouvé
    }

    @Override
    public String getUserDisplayName(String email) {
        try {
            User user = userRepository.findByEmailAndIsDeleted(email, false).orElse(null);
            if (user != null && user.getFirstandlastname() != null && !user.getFirstandlastname().isBlank()) {
                return user.getFirstandlastname();
            }
        } catch (Exception ignored) {}
        return email;
    }
}
