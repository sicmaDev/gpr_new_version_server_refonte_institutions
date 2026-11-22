package com.sicmagroup.gpr.api.claim;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Comparator;
import java.util.Objects;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.modelmapper.ModelMapper;
import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.sicmagroup.gpr.repository.ServicePointRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sicmagroup.gpr.api.Media.MediaResponse;
import com.sicmagroup.gpr.api.claimAudio.ClaimAudioResponse;
import com.sicmagroup.gpr.domain.dto.ApiResponseDto;
import com.sicmagroup.gpr.domain.dto.CategorieObjetDto;
import com.sicmagroup.gpr.domain.dto.ClaimDto;
import com.sicmagroup.gpr.domain.dto.ErrorResponse;
import com.sicmagroup.gpr.domain.dto.ExistingSolutionDto;
import com.sicmagroup.gpr.domain.dto.ExistingSolutionResponse;
import com.sicmagroup.gpr.domain.dto.LicenceControl;
import com.sicmagroup.gpr.domain.dto.ObjetDto;
import com.sicmagroup.gpr.domain.dto.SatisfactionMeasureDto;
import com.sicmagroup.gpr.domain.dto.ExtraContentResponse;
import com.sicmagroup.gpr.domain.dto.SolutionDto;
import com.sicmagroup.gpr.domain.dto.chat.ChatDto;
import com.sicmagroup.gpr.domain.dto.chat.MessageDto;
import com.sicmagroup.gpr.domain.dto.chat.UserVoteDto;
import com.sicmagroup.gpr.domain.dto.chat.VoteDto;
import com.sicmagroup.gpr.domain.dto.claimResponse.CollectionChannelResponse;
import com.sicmagroup.gpr.domain.dto.claimResponse.ExternalRecourseResponse;
import com.sicmagroup.gpr.domain.dto.claimResponse.LanguageResponse;
import com.sicmagroup.gpr.domain.dto.claimResponse.ObjetResponse;
import com.sicmagroup.gpr.domain.dto.claimResponse.ProductResponse;
import com.sicmagroup.gpr.domain.dto.claimResponse.ServicePointResponse;
import com.sicmagroup.gpr.domain.dto.claimResponse.UserResponse;
import com.sicmagroup.gpr.domain.enumeration.ClaimStatus;
import com.sicmagroup.gpr.domain.enumeration.ClaimType;
import com.sicmagroup.gpr.domain.enumeration.GravityLevel;
import com.sicmagroup.gpr.domain.enumeration.Role;
import com.sicmagroup.gpr.domain.model.CategorieObjet;
import com.sicmagroup.gpr.domain.model.Claim;
import com.sicmagroup.gpr.domain.model.ClaimAudio;
import com.sicmagroup.gpr.domain.model.CollectionChannel;
import com.sicmagroup.gpr.domain.model.ExistingSolution;
import com.sicmagroup.gpr.domain.model.ExternalRecourse;
import com.sicmagroup.gpr.domain.model.Language;
import com.sicmagroup.gpr.domain.model.Media;
import com.sicmagroup.gpr.domain.model.Objet;
import com.sicmagroup.gpr.domain.model.Product;
import com.sicmagroup.gpr.domain.model.SatisfactionMeasure;
import com.sicmagroup.gpr.domain.model.ServicePoint;
import com.sicmagroup.gpr.domain.model.Solution;
import com.sicmagroup.gpr.domain.model.Suggestion;
import com.sicmagroup.gpr.domain.model.User;
import com.sicmagroup.gpr.domain.model.chat.Chat;
import com.sicmagroup.gpr.domain.model.chat.Message;
import com.sicmagroup.gpr.domain.model.chat.UserVote;
import com.sicmagroup.gpr.domain.model.ExtraContent;
import com.sicmagroup.gpr.domain.model.chat.Vote;
import com.sicmagroup.gpr.service.auth.AuthenticationServiceImpl;
import com.sicmagroup.gpr.service.claim.ClaimServiceImpl;
import com.sicmagroup.gpr.service.claimAudio.ClaimAudioServiceImpl;
import com.sicmagroup.gpr.service.existingSolution.ExistingSolutionServiceImpl;
import com.sicmagroup.gpr.service.externalRecourse.ExternalRecourseServiceImpl;
import com.sicmagroup.gpr.service.media.MediaServiceImpl;
import com.sicmagroup.gpr.service.servicePoint.ServicePointServiceImpl;
import com.sicmagroup.gpr.service.solution.SolutionServiceImpl;
import com.sicmagroup.gpr.service.suggestion.SuggestionServiceImpl;
import com.sicmagroup.gpr.utils.Utils;
import com.sicmagroup.gpr.utils.PiecesJointes;
import com.sicmagroup.gpr.domain.dto.TrashDto;
import com.sicmagroup.gpr.domain.dto.PhoneCheckResponseDto;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestPart;

@RestController
@RequestMapping("/api/v1/claim")
@RequiredArgsConstructor
public class ClaimController {
    private final com.sicmagroup.gpr.sla.service.EcheanceObjet echeanceObjet;

    private final ClaimServiceImpl service;
    private final com.sicmagroup.gpr.service.claim.BrouillonSolutionService brouillonSolutionService;
    private final com.sicmagroup.gpr.service.ia.RattachementAnalyseIa rattachementIa;
    private final SuggestionServiceImpl suggestionServiceImpl;
    private final ModelMapper modelMapper;
    private final ExternalRecourseServiceImpl externalRecourseServiceImpl;

    private final AuthenticationServiceImpl authService;
    private final SolutionServiceImpl solutionServiceImpl;
    private final MediaServiceImpl mediaService;
    private final ClaimAudioServiceImpl claimAudioServiceImpl;
    private final ServicePointServiceImpl spServiceImpl;
    private final ExistingSolutionServiceImpl existingSolutionServiceImpl;

    private final ServicePointRepository spRepository;

    @GetMapping("/list/all")
    public ResponseEntity<ApiResponseDto> getAllClaim() {
        List<Claim> allClaims = service.getAll(ClaimType.CLAIM);
        List<ClaimDto> allClaimDtos = allClaims.stream().map(this::convertToDto).collect(Collectors.toList());
        ApiResponseDto apiResponseDto;
        apiResponseDto = ApiResponseDto
                .builder()
                .status(true)
                .content(allClaimDtos)
                .build();
        return ResponseEntity.ok(apiResponseDto);
    }

    @GetMapping("/getFilesBy/{claimId}")
    public ResponseEntity<ApiResponseDto> getAllFilesForAClaim(@PathVariable(name = "claimId") Long claimId) {
        ApiResponseDto apiResponseDto = ApiResponseDto.builder().build();
        Claim claim = Claim.builder().build();
        try {
            claim = service.getById(claimId);

        } catch (NotFoundException e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message("Claim not found").title("NOT FOUND EXCEPTION").build())
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
        }
        List<Media> medias = mediaService.getFileByClaim(claim);
        List<MediaResponse> mediaResponses = medias.stream().map(this::convertToResponse).collect(Collectors.toList());
        // System.out.println("medias.size");
        // System.out.println(medias.size());

        apiResponseDto = ApiResponseDto
                .builder()
                .status(true)
                .content(mediaResponses)
                .build();
        return ResponseEntity.ok(apiResponseDto);
    }

    @GetMapping("/getAudiosBy/{claimId}")
    public ResponseEntity<List<ClaimAudioResponse>> getAllClaimAudioForAClaim(
            @PathVariable(name = "claimId") Long claimId) {
        ApiResponseDto apiResponseDto = ApiResponseDto.builder().build();
        Claim claim = Claim.builder().build();
        try {
            claim = service.getById(claimId);

        } catch (NotFoundException e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message("Claim not found").title("NOT FOUND EXCEPTION").build())
                    .build();
            return ResponseEntity.notFound().build();
        }
        List<ClaimAudioResponse> medias = claimAudioServiceImpl.getAudioByClaim(claim);
        // List<MediaResponse> mediaResponses =
        // medias.stream().map(this::convertToResponse).collect(Collectors.toList());
        // System.out.println("medias.size");
        // System.out.println(medias.size());

        apiResponseDto = ApiResponseDto
                .builder()
                .status(true)
                .content(medias)
                .build();
        return ResponseEntity.ok(medias);
    }

    @GetMapping("/list")
    public ResponseEntity<ApiResponseDto> getAllClaimWithoutTempSave() {
        ApiResponseDto apiResponseDto;
        UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        User connectedUser = User.builder().build();
        List<Claim> allClaims = new ArrayList<>();
        try {
            connectedUser = authService.getByEmail(collectorDetails.getUsername());
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message("Utilisateur introuvable").title("NOT FOUND EXCEPTION")
                            .build())
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
        }
        allClaims = service.getAllNotTempSave(ClaimType.CLAIM);
        List<Claim> tmpClaims = new ArrayList<>();
        List<ServicePoint> allServicePoints = spServiceImpl.all();
        if (connectedUser.isRa()) {
            // Récupérer le point de service de l'utilisateur
            ServicePoint servicePoint = connectedUser.getServicePoint();
            Long raId = connectedUser.getId();
            // Récupérer tous les points de service dont le direction_id est égal à l'ID du point de service de l'utilisateur
            List<ServicePoint> relatedServicePoints = spServiceImpl.getByDirectionId(servicePoint.getId());
            relatedServicePoints.add(servicePoint);

            // Comparaison par ID plutôt que par égalité d'entité JPA : ServicePoint
            // est annotée @Data (Lombok), qui génère un equals()/hashCode() sur TOUS
            // les champs, y compris les collections @OneToMany chargées paresseusement
            // — deux instances de la même agence chargées via des requêtes différentes
            // peuvent donc ne jamais être "égales", faisant échouer contains()/equals().
            Set<Long> scopedServicePointIds = relatedServicePoints.stream()
                    .map(ServicePoint::getId)
                    .collect(Collectors.toSet());
            allClaims = allClaims.stream()
                .filter(claim -> (claim.getServicePoint() != null
                        && scopedServicePointIds.contains(claim.getServicePoint().getId()))
                || (claim.getTreatmentAffectedTo() != null && claim.getTreatmentAffectedTo().getId().equals(raId))
                || (claim.getTransmittedTo() != null && claim.getTransmittedTo().getId().equals(raId)))
                .collect(Collectors.toList());
        }else if (!connectedUser.canAffectTreatment() && !connectedUser.getAdditionalrole().equals(Role.PILOTE)
                && !connectedUser.getAdditionalrole().equals(Role.DE)) {

            for (Claim claim : allClaims) {
                if (claim.getCollector() == connectedUser || claim.getTreatmentAffectedTo() == connectedUser) {
                    // allClaims.remove(claim);
                    tmpClaims.add(claim);
                }
            }
            allClaims = tmpClaims;
        }

        // if user have H14 habilitation it can see all claims
        // if user don't it can see claims he saved and clamed affected to him for
        // treatment in this case
        // user can see only specific information about the claim
        List<ClaimDto> allClaimDtos = allClaims.stream()
            .sorted(Comparator.comparing(Claim::getCreatedAt).reversed())
            .map(this::convertToDto)
            .collect(Collectors.toList());

        apiResponseDto = ApiResponseDto
                .builder()
                .status(true)
                .content(allClaimDtos)
                .build();
        return ResponseEntity.ok(apiResponseDto);
    }

    @GetMapping("/{code}/details")
    public ResponseEntity<ApiResponseDto> getClaim(@PathVariable String code) {
        ApiResponseDto apiResponseDto;
        Claim claim;
        try {
            claim = service.getByCode(code);
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(true)
                    .content(convertToDto(claim))
                    .build();
            return ResponseEntity.ok(apiResponseDto);
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message("Claim not found").title("NOT FOUND EXCEPTION").build())
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
        }

    }

    // @GetMapping("/{code}/details/client")
    public ClaimDto getClaimClient(@PathVariable String code) {
        ApiResponseDto apiResponseDto;
        Claim claim;
        try {
            claim = service.getByCodeClient(code);
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(true)
                    .content(convertToDto(claim))
                    .build();
            // return ResponseEntity.ok(apiResponseDto);
            return convertToDto(claim);
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message("Claim not found").title("NOT FOUND EXCEPTION").build())
                    .build();
            return null;
            // return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
        }

    }

    public ClaimDto getClaimWithAudiosByClientCode(String codeClient) throws Exception {
        Claim claim = service.getByCodeClient(codeClient);
        List<ClaimAudioResponse> audioResponses = claimAudioServiceImpl.getAudioByClaim(claim);
        ClaimDto claimDto = modelMapper.map(claim, ClaimDto.class);
        claimDto.setAudios(audioResponses);
    
        return claimDto;
    }
    
    
    public ClaimDto getClaimWithMediasByClientCode(String codeClient) throws Exception {
        Claim claim = service.getByCodeClient(codeClient);
        List<Media> medias = mediaService.getFileByClaim(claim);
    
        List<MediaResponse> mediaResponses = medias.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    
        ClaimDto claimDto = modelMapper.map(claim, ClaimDto.class);
        claimDto.setMedias(mediaResponses);
    
        return claimDto;
    }
    
    
    @GetMapping(value = "/listTreat")
    public ResponseEntity<ApiResponseDto> getTreatList() {

        List<Claim> allClaims = new ArrayList<>();
        ApiResponseDto apiResponseDto;

        // vérification de la licence

        UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        User connectedUser = User.builder().build();
        try {
            connectedUser = authService.getByEmail(collectorDetails.getUsername());
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message("Utilisateur introuvable")
                            .title("NOT FOUND EXCEPTION")
                            .build())
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
        }

        if (connectedUser.isRa()) {

            // Filtrer les réclamations appartenant au même point de service que l'utilisateur
            allClaims = service.getAllByTypeAndStatusIn(ClaimType.CLAIM, Arrays.asList(ClaimStatus.SAVED,
            ClaimStatus.AFFECTED, ClaimStatus.TO_APPROUVED, ClaimStatus.DESAPPROUVED));
            Long raId = connectedUser.getId();

            // Récupérer le point de service de l'utilisateur
            ServicePoint servicePoint = connectedUser.getServicePoint();

            // Récupérer tous les points de service dont le direction_id est égal à l'ID du point de service de l'utilisateur
            List<ServicePoint> relatedServicePoints = spServiceImpl.getByDirectionId(servicePoint.getId());
            relatedServicePoints.add(servicePoint);

            // Comparaison par ID plutôt que par égalité d'entité JPA (voir plus haut
            // dans ce fichier pour l'explication du piège @Data + collections lazy).
            Set<Long> scopedServicePointIds = relatedServicePoints.stream()
                    .map(ServicePoint::getId)
                    .collect(Collectors.toSet());
            allClaims = allClaims.stream()
                .filter(claim -> (claim.getServicePoint() != null
                        && scopedServicePointIds.contains(claim.getServicePoint().getId()))
                || (claim.getTreatmentAffectedTo() != null && claim.getTreatmentAffectedTo().getId().equals(raId))
                || (claim.getTransmittedTo() != null && claim.getTransmittedTo().getId().equals(raId)))
                .collect(Collectors.toList());
            // plaintes pour lesquelles le RA est invité dans une session de chat
            allClaims = service.getClaimsWhenUserIsInGuestChat(connectedUser, new ArrayList<>(allClaims), ClaimType.CLAIM);
        }else if (connectedUser.canAffectTreatment() || (connectedUser.getAdditionalrole().equals(Role.PILOTE)
                || connectedUser.getAdditionalrole().equals(Role.DE))) {
            // System.out.println(connectedUser.getPoste().getHabilitations());
            allClaims = service.getAllByTypeAndStatusIn(ClaimType.CLAIM, Arrays.asList(ClaimStatus.SAVED,
                    ClaimStatus.AFFECTED, ClaimStatus.TO_APPROUVED, ClaimStatus.DESAPPROUVED));

            if (connectedUser.canAffectTreatment() || connectedUser.getAdditionalrole().equals(Role.DE)
                    || connectedUser.getAdditionalrole().equals(Role.PILOTE)) {
                List<Claim> moreClaim = service.getAllByTypeAndStatusIn(ClaimType.CLAIM,
                        Arrays.asList(ClaimStatus.UNSATISFIED, ClaimStatus.PARTIAL_SATISFIED,
                                ClaimStatus.CLASSED));
                allClaims.addAll(moreClaim);
            }

            if (connectedUser.getAdditionalrole().equals(Role.DE)) {
                allClaims = service.getClaimsWhenUserIsInGuestChatSuper(connectedUser, allClaims, ClaimType.CLAIM);
            }
        } else {
            // voir les réclamations qu'on à affecter à l'utilisateur et qu'il peut traiter
            allClaims = service.getAllByTypeAndCollectorAndStatusOrTreatmentAffectedToAndStatusIn(
                    ClaimType.CLAIM,
                    ClaimStatus.SAVED, connectedUser,
                    Arrays.asList(ClaimStatus.AFFECTED, ClaimStatus.TO_APPROUVED,
                            ClaimStatus.DESAPPROUVED));

            allClaims = service.getClaimsWhenUserIsInGuestChat(connectedUser, allClaims, ClaimType.CLAIM);
            allClaims = service.addDisapprovedClaimsAuthoredBy(connectedUser, ClaimType.CLAIM, allClaims);
        }
        List<ClaimDto> allClaimDtos = allClaims.stream()
            .sorted(Comparator.comparing(Claim::getCreatedAt).reversed())
            .map(this::convertToDto)
            .collect(Collectors.toList());
        apiResponseDto = ApiResponseDto
                .builder()
                .status(true)
                .content(allClaimDtos)
                .build();
        return ResponseEntity.ok(apiResponseDto);
    }

    @GetMapping(value = "/list/{status}")
    public ResponseEntity<ApiResponseDto> getAllClaimBasedOnStatus(@PathVariable ClaimStatus status) {
        // ClaimStatus claimStatus = ClaimStatus.valueOf(status);
        // System.out.println(claimStatus.toString());
        List<Claim> allClaims = new ArrayList<>();
        ApiResponseDto apiResponseDto;
        User collector;
        // 
        UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
        .getPrincipal();

        User connectedUser = User.builder().build();
        try {
            connectedUser = authService.getByEmail(collectorDetails.getUsername());
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message("Utilisateur introuvable")
                            .title("NOT FOUND EXCEPTION")
                            .build())
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
        }
        if (status == ClaimStatus.TEMP_SAVED) {
           
            try {
                collector = authService.getByEmail(collectorDetails.getUsername());
                allClaims = service.getAllByTypeStatusCollector(ClaimType.CLAIM, status, collector);


                 List<Claim> filteredClaims = new ArrayList<>();
                //recuperer pour le pilote les suggestions du bot 
                // System.out.println("tolotolo : "+connectedUser.getAdditionalrole() );               
                if (connectedUser.canAffectTreatment() || connectedUser.getAdditionalrole().equals(Role.PILOTE)) {
                    List<Claim> allClaimsTmp = service.getClaimByStatus(ClaimType.CLAIM, status);
                   
                    for (Claim claim : allClaimsTmp) {
                       if (claim.getCode().startsWith("bot") && 
                            allClaims.stream().noneMatch(c -> c.getId().equals(claim.getId()))) {
                            allClaims.add(claim);
                       }
                    }
                }
            } catch (Exception e) {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(ErrorResponse.builder().message("Utilisateur introuvable").title("NOT FOUND EXCEPTION")
                                .build())
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
            }

        } else if (status == ClaimStatus.TREAT) {
            allClaims = service.getAllWithLatestApprouvedSolutionByTypeAndStatusIn(ClaimType.CLAIM,
                    Arrays.asList(ClaimStatus.TREAT));
            allClaims = service.restrictClaimsToMeasureScope(allClaims, connectedUser);
        } else {
            allClaims = service.getClaimByStatus(ClaimType.CLAIM, status);
        }        
        List<ClaimDto> allClaimDtos = allClaims.stream()
            .sorted(Comparator.comparing(Claim::getCreatedAt).reversed())
            .map(this::convertToDto)
            .collect(Collectors.toList());

        apiResponseDto = ApiResponseDto
                .builder()
                .status(true)
                .content(allClaimDtos)
                .build();
        return ResponseEntity.ok(apiResponseDto);
    }

    @GetMapping(value = "/listAssuranceSatisfaction")
    public ResponseEntity<ApiResponseDto> getAllClaimUnOrPartial() {
        // ClaimStatus claimStatus = ClaimStatus.valueOf(status);
        // System.out.println(claimStatus.toString());
        List<Claim> allClaims = new ArrayList<>();
        ApiResponseDto apiResponseDto;
        UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        User connectedUser;
        try {
            connectedUser = authService.getByEmail(collectorDetails.getUsername());
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message("Utilisateur introuvable")
                            .title("NOT FOUND EXCEPTION")
                            .build())
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
        }
        allClaims = service.getAllWithApprovedSolutionByTypeAndStatus(ClaimType.CLAIM,
                Arrays.asList(ClaimStatus.UNSATISFIED, ClaimStatus.PARTIAL_SATISFIED));
        allClaims = service.restrictClaimsToMeasureScope(allClaims, connectedUser);
        List<ClaimDto> allClaimDtos = allClaims.stream()
            .sorted(Comparator.comparing(Claim::getCreatedAt).reversed())
            .map(this::convertToDto)
            .collect(Collectors.toList());

        apiResponseDto = ApiResponseDto
                .builder()
                .status(true)
                .content(allClaimDtos)
                .build();
        return ResponseEntity.ok(apiResponseDto);
    }

    @GetMapping(value = "/PARTIAL_SATISFIED")
    public ResponseEntity<ApiResponseDto> getAllClaimPartial() {
        // ClaimStatus claimStatus = ClaimStatus.valueOf(status);
        // System.out.println(claimStatus.toString());
        List<Claim> allClaims = new ArrayList<>();
        ApiResponseDto apiResponseDto;
        UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        User connectedUser;
        try {
            connectedUser = authService.getByEmail(collectorDetails.getUsername());
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message("Utilisateur introuvable")
                            .title("NOT FOUND EXCEPTION")
                            .build())
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
        }
        allClaims = service.getAllWithApprovedSolutionByTypeAndStatus(ClaimType.CLAIM,
                Arrays.asList(ClaimStatus.PARTIAL_SATISFIED));
        allClaims = service.restrictClaimsToMeasureScope(allClaims, connectedUser);
        List<ClaimDto> allClaimDtos = allClaims.stream().map(this::convertToDto).collect(Collectors.toList());

        apiResponseDto = ApiResponseDto
                .builder()
                .status(true)
                .content(allClaimDtos)
                .build();
        return ResponseEntity.ok(apiResponseDto);
    }


    @PostMapping(value = "/add/extra", consumes = { MediaType.APPLICATION_OCTET_STREAM_VALUE,
            MediaType.MULTIPART_FORM_DATA_VALUE })
    public ResponseEntity<ApiResponseDto> saveExtraClaim(
            @RequestPart("claim_id") String claim_id,
            @RequestPart(name = "contenu", required = false) String contenu,
            @RequestPart(name = "files", required = false) MultipartFile[] files,
            @RequestPart(name = "audios", required = false) MultipartFile[] audios, HttpServletRequest request)
            throws JsonMappingException, JsonProcessingException {

        ApiResponseDto apiResponseDto;
        try {
            if(contenu == null && (files == null || files.length ==0 ) &&  (audios == null || audios.length ==0 ) ){
                throw new Exception("Les parametres ne sont pas valides");
            }
            boolean isFile = contenu == null;
            ExtraContent extraContent = ExtraContent.builder()
                    .contenu(contenu)
                    .status(null)
                    .file(isFile)
                    .claim(null)
                    .suggestion(null)
                    .build();

            Claim claim = service.saveExtra(extraContent, files, audios, Long.parseLong(claim_id));
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(true)
                    .content(convertToDto(claim))
                    .build();

            return ResponseEntity.ok(apiResponseDto);

        } catch (Exception e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION TGHROW").build())
                    .build();
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
            }
        }
    }


    @PostMapping(value = "/add", consumes = { MediaType.APPLICATION_OCTET_STREAM_VALUE,
            MediaType.MULTIPART_FORM_DATA_VALUE })
    public ResponseEntity<ApiResponseDto> saveClaim(@RequestPart("claim") String claimRequest,
            @RequestPart(name = "files", required = false) MultipartFile[] files,
            @RequestPart(name = "audios", required = false) MultipartFile[] audios, HttpServletRequest request)
            throws JsonMappingException, JsonProcessingException {
        ApiResponseDto apiResponseDto;
        apiResponseDto = Utils.verifyLicence();
        if (apiResponseDto.isStatus() && apiResponseDto.getContent().getClass() == LicenceControl.class) {
            LicenceControl lc = (LicenceControl) apiResponseDto.getContent();
            if (lc.isActif()) {
                ObjectMapper mapper = new ObjectMapper();
                ClaimRequest claimRequest2 = mapper.readValue(claimRequest, ClaimRequest.class);

                try {
                    PiecesJointes.valider(files, audios);
                    boolean servicePointIsActif = spServiceImpl.isActif(claimRequest2.getServicePointId());
                    boolean userIsActif = authService.isActif(claimRequest2.getCollectorId());
                    if(!userIsActif || !servicePointIsActif){
                        throw new Exception("Point de Service ou Utilisateur désactivé");
                    }
                    SaveRequest saveRequest = SaveRequest.builder().claimRequest(claimRequest2).files(files)
                            .audios(audios)
                            .remoteAddress(request.getRemoteAddr()).build();

                    Claim claim = rattachementIa.rattacher(service.saveClaim(saveRequest,
                            ClaimType.CLAIM), claimRequest2.getCorrelationId());
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(true)
                            .content(convertToDto(claim))
                            .build();
                    return ResponseEntity.ok(apiResponseDto);
                }  catch (Exception e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW")
                            .key("DUPLICATE_CLAIM")
                            .build())
                    .build();
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
            }
                }
            } else {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(lc)
                        .build();

                return ResponseEntity.ok(apiResponseDto);
            }

        } else {

            return ResponseEntity.ok(apiResponseDto);
        }
    }

    @PostMapping(value = "/save_temp", consumes = { MediaType.APPLICATION_OCTET_STREAM_VALUE,
            MediaType.MULTIPART_FORM_DATA_VALUE })
    public ResponseEntity<ApiResponseDto> saveTempClaim(@RequestPart("claim") String claimRequest,
            @RequestPart(name = "files", required = false) MultipartFile[] files,
            @RequestPart(name = "audios", required = false) MultipartFile[] audios, HttpServletRequest request)
            throws JsonMappingException, JsonProcessingException {
        ApiResponseDto apiResponseDto;

        ObjectMapper mapper = new ObjectMapper();
        ClaimRequest claimRequest2 = mapper.readValue(claimRequest, ClaimRequest.class);
        apiResponseDto = Utils.verifyLicence();

        if (apiResponseDto.isStatus() && apiResponseDto.getContent().getClass() == LicenceControl.class) {
            LicenceControl lc = (LicenceControl) apiResponseDto.getContent();
            if (lc.isActif()) {
                try {
                    PiecesJointes.valider(files, audios);
                    SaveRequest saveRequest = SaveRequest.builder().claimRequest(claimRequest2).files(files)
                            .audios(audios)
                            .remoteAddress(request.getRemoteAddr()).build();

                    Claim claim = rattachementIa.rattacher(service.saveTempClaim(saveRequest,
                            ClaimType.CLAIM), claimRequest2.getCorrelationId());
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(true)
                            .content(convertToDto(claim))
                            .build();
                    return ResponseEntity.ok(apiResponseDto);
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    if (e.getMessage() != null && e.getMessage().contains("not found")) {
                        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                    } else {
                        // System.out.println(claimRequest2.getContent());
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                    }
                }
            } else {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(lc)
                        .build();

                return ResponseEntity.ok(apiResponseDto);
            }

        } else {

            return ResponseEntity.ok(apiResponseDto);
        }
    }

    @PutMapping("/affectTreatment")
    public ResponseEntity<ApiResponseDto> affectTreatmentTo(@RequestBody AffectTreatmentRequest request,
            HttpServletRequest httpRequest) {
        ApiResponseDto apiResponseDto;
        Claim claim = new Claim();
        apiResponseDto = Utils.verifyLicence();

        if (apiResponseDto.isStatus() && apiResponseDto.getContent().getClass() == LicenceControl.class) {
            LicenceControl lc = (LicenceControl) apiResponseDto.getContent();
            if (lc.isActif()) {
                try {
                    claim = service.getById(request.getClaimId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
                User affectedBy = new User();
                try {
                    affectedBy = authService.getById(request.getAffectorId());
                    if (!affectedBy.canAffectTreatment() && !affectedBy.getAdditionalrole().equals(Role.PILOTE) && !affectedBy.isRa()) {
                        throw new Exception("L'utilisateur n'est pas habilité à effectuer cette action");
                    }
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
                User affectedTo = new User();
                try {
                    affectedTo = authService.getById(request.getAffectToId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
                if (claim.getObjet().getRisqueLevel() == GravityLevel.GRAVE && !affectedTo.canTreatHighRiskClaim()) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder()
                                    .message(
                                            "L'utilisateur choisi n'est pas habilité à traiter des réclamations à risque "
                                                    + GravityLevel.GRAVE.name())
                                    .title("Opération non autorisée").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                } else if (claim.getObjet().getRisqueLevel() == GravityLevel.MOYEN
                        && !affectedTo.canTreatMiddleRiskClaim()) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder()
                                    .message(
                                            "L'utilisateur choisi n'est pas habilité à traiter des réclamations à risque "
                                                    + GravityLevel.MOYEN.name())
                                    .title("Opération non autorisée").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                } else if (claim.getObjet().getRisqueLevel() == GravityLevel.MINEUR
                        && !affectedTo.canTreatMinorRiskClaim()) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder()
                                    .message(
                                            "L'utilisateur choisi n'est pas habilité à traiter des réclamations à risque "
                                                    + GravityLevel.MINEUR.name())
                                    .title("Opération non autorisée").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                }

                try {
                    // System.out.println("anomymat" + request.getAffectedAnonymous());
                    claim = service.affectTreatmentToUser(claim, affectedTo, affectedBy, request.getAffectedAnonymous(),
                            httpRequest.getRemoteAddr(), request);
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(true)
                            .content(convertToDto(claim))
                            .build();
                    return ResponseEntity.ok(apiResponseDto);
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
            } else {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(lc)
                        .build();

                return ResponseEntity.ok(apiResponseDto);
            }

        } else {

            return ResponseEntity.ok(apiResponseDto);
        }
    }

    @PutMapping("/treatClaim")
    public ResponseEntity<ApiResponseDto> treatClaim(@RequestBody ProposedSolutionRequest request) {
        ApiResponseDto apiResponseDto;
        apiResponseDto = Utils.verifyLicence();

        if (apiResponseDto.isStatus() && apiResponseDto.getContent().getClass() == LicenceControl.class) {
            LicenceControl lc = (LicenceControl) apiResponseDto.getContent();
            if (lc.isActif()) {
                Claim claim = new Claim();
                User treator = new User();
                // System.out.println("Here 0 ");
                try {
                    claim = service.getById(request.getClaimId()); 
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("Réclamation introuvable")
                                    .build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
                // System.out.println("Here 1 ");
                try {
                    treator = authService.getById(request.getTreatorId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("Réclamation introuvable")
                                    .build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
                // System.out.println("Here 2 ");
                if (claim.getObjet().getRisqueLevel() == GravityLevel.GRAVE &&
                        (!treator.getAdditionalrole().equals(Role.DE))
                        && !treator.canTreatHighRiskClaim()) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(
                                    ErrorResponse.builder()
                                            .message("Vous n'êtes pas habilité à traiter cette réclamation GRAVE")
                                            .title("Habilitation manquante").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiResponseDto);
                } else if (claim.getObjet().getRisqueLevel() == GravityLevel.MOYEN &&
                        (!treator.getAdditionalrole().equals(Role.DE))
                        && !treator.canTreatMiddleRiskClaim()) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder()
                                    .message("Vous n'êtes pas habilité à traiter cette réclamation à risque MOYEN")
                                    .title("Habilitation manquante").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiResponseDto);
                }

                else if (claim.getObjet().getRisqueLevel() == GravityLevel.MINEUR &&
                        !treator.canTreatMinorRiskClaim()) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder()
                                    .message("Vous n'êtes pas habilité à traiter cette réclamation à risque  MINEUR")
                                    .title("Habilitation manquante").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiResponseDto);
                }
                System.out.println("Here 3 ");
                try {
                    claim = service.treatClaim(claim, treator, request);
                    // System.out.println("Here 13 ");
                    // System.out.println(claim);
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(true)
                            .content(convertToDto(claim))
                            .build();
                    return ResponseEntity.ok(apiResponseDto);
                } catch (Exception e) {
                    // System.out.println("Here 14 ");
                    // System.out.println(claim);
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
            } else {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(lc)
                        .build();

                return ResponseEntity.ok(apiResponseDto);
            }

        } else {

            return ResponseEntity.ok(apiResponseDto);
        }
    }

    @PutMapping(value = "/measureSatisfaction")
    public ResponseEntity<ApiResponseDto> measureSatisfactioEntity(@RequestBody MeasureSatisfactionRequest request) {
        ApiResponseDto apiResponseDto = new ApiResponseDto();
        Claim claim = new Claim();
        apiResponseDto = Utils.verifyLicence();

        if (apiResponseDto.isStatus() && apiResponseDto.getContent().getClass() == LicenceControl.class) {
            LicenceControl lc = (LicenceControl) apiResponseDto.getContent();
            if (lc.isActif()) {
                try {
                    claim = service.getById(request.getClaimId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                if (claim.getStatus() != ClaimStatus.TREAT) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message("Status de la réclamation invalide.")
                                    .title("Opération impossible").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                Solution solution = new Solution();

                try {
                    solution = solutionServiceImpl.getById(request.getSolutionId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                User measurer = new User();

                try {
                    measurer = authService.getById(request.getMeasurerId());

                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                if (!measurer.canMeasureClaim() && !measurer.getAdditionalrole().equals(Role.PILOTE)
                        && !measurer.getAdditionalrole().equals(Role.DE) && !measurer.isRa()) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(
                                    ErrorResponse.builder().message("Vous n'êtes pas hailité à mesurer une réclamation")
                                            .title("Habilitation manquante").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiResponseDto);
                }

                claim = service.measureClaim(claim, solution, measurer, request.getSatisfactionStatus(),
                        request.getCommentaire());

                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(true)
                        .content(convertToDto(claim))
                        .build();
                return ResponseEntity.status(HttpStatus.OK).body(apiResponseDto);
            } else {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(lc)
                        .build();

                return ResponseEntity.ok(apiResponseDto);
            }

        } else {

            return ResponseEntity.ok(apiResponseDto);
        }
    }

    @PutMapping(value = "/unapprouvedSolution")
    public ResponseEntity<ApiResponseDto> unApprouvedSolution(@RequestBody UnApprouvedRequest request) {
        ApiResponseDto apiResponseDto = new ApiResponseDto();
        apiResponseDto = Utils.verifyLicence();

        if (apiResponseDto.isStatus() && apiResponseDto.getContent().getClass() == LicenceControl.class) {
            LicenceControl lc = (LicenceControl) apiResponseDto.getContent();
            if (lc.isActif()) {
                // System.out.println("here 1");
                Claim claim = new Claim();
                try {
                    claim = service.getById(request.getClaimId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
                // System.out.println("here 2");
                if (claim.getStatus() != ClaimStatus.TREAT) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message("Status de la réclamation invalide.")
                                    .title("Opération impossible").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
                Solution solution = new Solution();
                // System.out.println("here 3");
                try {
                    solution = solutionServiceImpl.getById(request.getSolutionId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                User unapprouver = new User();

                try {
                    unapprouver = authService.getById(request.getUnApprouverId());

                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
                // System.out.println("here 4");
                if (!unapprouver.getAdditionalrole().equals(Role.DE)) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message("Utilisateur non autorisé")
                                    .title("Opération impossible").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                }
                claim = service.unApprouvedSolution(claim, solution, unapprouver, request.getMotifDesaprobation());
                // System.out.println("here 5");
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(true)
                        .content(convertToDto(claim))
                        .build();

                return ResponseEntity.status(HttpStatus.OK).body(apiResponseDto);
            } else {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(lc)
                        .build();

                return ResponseEntity.ok(apiResponseDto);
            }

        } else {

            return ResponseEntity.ok(apiResponseDto);
        }
    }

    @PutMapping(value = "/approuvedSolution")
    public ResponseEntity<ApiResponseDto> approuvedSolution(@RequestBody ApprouvedRequest request) {
        ApiResponseDto apiResponseDto = new ApiResponseDto();
        apiResponseDto = Utils.verifyLicence();

        if (apiResponseDto.isStatus() && apiResponseDto.getContent().getClass() == LicenceControl.class) {
            LicenceControl lc = (LicenceControl) apiResponseDto.getContent();
            if (lc.isActif()) {
                Claim claim = new Claim();
                try {
                    claim = service.getById(request.getClaimId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                if (claim.getStatus() != ClaimStatus.TO_APPROUVED) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message("Status de la réclamation invalide.")
                                    .title("Opération impossible").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
                Solution solution = new Solution();

                try {
                    solution = solutionServiceImpl.getById(request.getSolutionId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                User approuver = new User();

                try {
                    approuver = authService.getById(request.getApprouverId());

                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                claim = service.approuvedSolution(claim, solution, approuver);

                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(true)
                        .content(convertToDto(claim))
                        .build();

                return ResponseEntity.status(HttpStatus.OK).body(apiResponseDto);
            } else {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(lc)
                        .build();

                return ResponseEntity.ok(apiResponseDto);
            }

        } else {

            return ResponseEntity.ok(apiResponseDto);
        }
    }

    @PutMapping(value = "/classedClaim")
    public ResponseEntity<ApiResponseDto> classedClaim(
            @RequestBody ClassedClaimRequest request) {
        ApiResponseDto apiResponseDto = new ApiResponseDto();
        apiResponseDto = Utils.verifyLicence();

        if (apiResponseDto.isStatus() && apiResponseDto.getContent().getClass() == LicenceControl.class) {
            LicenceControl lc = (LicenceControl) apiResponseDto.getContent();
            if (lc.isActif()) {

                Claim claim = new Claim();
                try {
                    claim = service.getById(request.getClaimId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                User classer = new User();

                try {
                    classer = authService.getById(request.getUserId());

                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                if (!classer.canMeasureClaim() && !classer.getAdditionalrole().equals(Role.PILOTE)) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message("Opération non authorisée")
                                    .title("Habilitation insufissante").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiResponseDto);
                }

                List<ClaimStatus> authorizedClaimStatus = Arrays.asList(ClaimStatus.SATISFIED, ClaimStatus.UNSATISFIED,
                        ClaimStatus.PARTIAL_SATISFIED);

                if (authorizedClaimStatus.contains(claim.getStatus())) {
                    claim = service.classedClaim(claim, classer);
                } else {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder()
                                    .message("Une réclamation non mesurée ne peut pas être classée")
                                    .title("Opération impossible").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                }

                

                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(true)
                        .content(convertToDto(claim))
                        .build();

                return ResponseEntity.status(HttpStatus.OK).body(apiResponseDto);
            } else {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(lc)
                        .build();

                return ResponseEntity.ok(apiResponseDto);
            }

        } else {

            return ResponseEntity.ok(apiResponseDto);
        }
    }



    
    @PutMapping(value = "/PartialSatisfait")
    public ResponseEntity<ApiResponseDto> partialSatisfactionClaim(
            @RequestBody ClassedClaimRequest request) {
        ApiResponseDto apiResponseDto = new ApiResponseDto();
        apiResponseDto = Utils.verifyLicence();

        if (apiResponseDto.isStatus() && apiResponseDto.getContent().getClass() == LicenceControl.class) {
            LicenceControl lc = (LicenceControl) apiResponseDto.getContent();
            if (lc.isActif()) {

                Claim claim = new Claim();
                try {
                    claim = service.getById(request.getClaimId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                User classer = new User();

                try {
                    classer = authService.getById(request.getUserId());

                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                if (!classer.canMeasureClaim()) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message("Opération non authorisée")
                                    .title("Habilitation insufissante").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiResponseDto);
                }

                List<ClaimStatus> authorizedClaimStatus = Arrays.asList(ClaimStatus.SATISFIED, ClaimStatus.UNSATISFIED,
                        ClaimStatus.PARTIAL_SATISFIED);

                if (authorizedClaimStatus.contains(claim.getStatus())) {
                    claim = service.classedClaim(claim, classer);
                } else {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder()
                                    .message("Une réclamation non mesurée ne peut pas être classée")
                                    .title("Opération impossible").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                }

                

                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(true)
                        .content(convertToDto(claim))
                        .build();

                return ResponseEntity.status(HttpStatus.OK).body(apiResponseDto);
            } else {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(lc)
                        .build();

                return ResponseEntity.ok(apiResponseDto);
            }

        } else {

            return ResponseEntity.ok(apiResponseDto);
        }
    }






    @PutMapping(value = "/litigate")
    public ResponseEntity<ApiResponseDto> litigateClaim(
            @RequestBody LitigateClaimRequest request) {
        ApiResponseDto apiResponseDto = new ApiResponseDto();
        apiResponseDto = Utils.verifyLicence();
        if (apiResponseDto.isStatus() && apiResponseDto.getContent().getClass() == LicenceControl.class) {
            LicenceControl lc = (LicenceControl) apiResponseDto.getContent();
            if (lc.isActif()) {
                Claim claim = new Claim();
                try {
                    claim = service.getById(request.getClaimId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                User litigatUser = new User();

                try {
                    litigatUser = authService.getById(request.getUserId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
                if (request.getExternalRecourseChoosed().isEmpty()) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder()
                                    .message("Il faut au moins choisir un organe saisi comme recours externe")
                                    .title("Aucun recours externe trouvé").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                }
                List<ExternalRecourse> listChoosed = new ArrayList<>();
                for (int i = 0; i < request.getExternalRecourseChoosed().split(",").length; i++) {
                    try {
                        ExternalRecourse choisi = externalRecourseServiceImpl
                                .getById(Long.parseLong(request.getExternalRecourseChoosed().split(",")[i].trim()));
                        // Le même recours (ou un recours de même libellé) n'est retenu qu'une fois
                        boolean dejaChoisi = listChoosed.stream()
                                .anyMatch(r -> r.getId().equals(choisi.getId())
                                        || com.sicmagroup.gpr.utils.Libelles.memes(r.getLibelle(), choisi.getLibelle()));
                        if (!dejaChoisi) {
                            listChoosed.add(choisi);
                        }
                    } catch (Exception e) {
                        apiResponseDto = ApiResponseDto
                                .builder()
                                .status(false)
                                .content(ErrorResponse.builder().message(e.getMessage())
                                        .title("Recours externe " + request.getExternalRecourseChoosed().split(",")[i]
                                                + " introuvable")
                                        .build())
                                .build();
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                    }
                }

                if (!litigatUser.canMeasureClaim() && !litigatUser.getAdditionalrole().equals(Role.PILOTE)) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message("Opération non authorisée")
                                    .title("Habilitation insufissante").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(apiResponseDto);
                }

                List<ClaimStatus> authorizedClaimStatus = Arrays.asList(ClaimStatus.SATISFIED, ClaimStatus.UNSATISFIED,
                        ClaimStatus.PARTIAL_SATISFIED);

                if (authorizedClaimStatus.contains(claim.getStatus())) {
                    claim = service.litigateClaim(claim, litigatUser, listChoosed);
                } else {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder()
                                    .message("Une réclamation non mesurée ne peut pas être classée litigieuse")
                                    .title("Opération impossible").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                }

                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(true)
                        .content(convertToDto(claim))
                        .build();
                return ResponseEntity.status(HttpStatus.OK).body(apiResponseDto);
            } else {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(lc)
                        .build();

                return ResponseEntity.ok(apiResponseDto);
            }

        } else {

            return ResponseEntity.ok(apiResponseDto);
        }

    }

    @GetMapping(value = "/presolution/{objet}")
    public ResponseEntity<ApiResponseDto> getExistingSolutionListForObject(@PathVariable(name = "objet") Long id) {
        ApiResponseDto apiResponseDto;
        try {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(true)
                    .content(existingSolutionServiceImpl.getAllByObjet(id).stream().map(this::convertToDto)
                            .collect(Collectors.toList()))
                    .build();
            return ResponseEntity.ok(apiResponseDto);
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message(e.getMessage()).title("Something wrong").build())
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
        }

    }

    @PutMapping("/transmit_to")
    public ResponseEntity<ApiResponseDto> transmitClaim(@RequestBody TransmissionRequest request) {
        ApiResponseDto apiResponseDto = new ApiResponseDto();
        apiResponseDto = Utils.verifyLicence();
        if (apiResponseDto.isStatus() && apiResponseDto.getContent().getClass() == LicenceControl.class) {
            LicenceControl lc = (LicenceControl) apiResponseDto.getContent();
            if (lc.isActif()) {
                UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
                        .getPrincipal();
                User connectedUser = User.builder().build();
                try {
                    connectedUser = authService.getByEmail(collectorDetails.getUsername());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message("Utilisateur introuvable")
                                    .title("NOT FOUND EXCEPTION")
                                    .build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }

                Claim claim = new Claim();
                try {
                    claim = service.getById(request.getClaimId());
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
                }
               
                try {
                    claim = service.transmitClaim(claim, request.getComment());
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(true)
                            .content(convertToDto(claim))
                            .build();
                    return ResponseEntity.ok(apiResponseDto);
                } catch (Exception e) {
                    apiResponseDto = ApiResponseDto
                            .builder()
                            .status(false)
                            .content(ErrorResponse.builder().message(e.getMessage()).title("EXCEPTION THROW").build())
                            .build();
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                }
            } else {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(lc)
                        .build();

                return ResponseEntity.ok(apiResponseDto);
            }

        } else {

            return ResponseEntity.ok(apiResponseDto);
        }
    }

    @GetMapping("/{id}/transmissions")
    public ResponseEntity<ApiResponseDto> getTransmissionHistory(@PathVariable Long id) {
        ApiResponseDto apiResponseDto = ApiResponseDto
                .builder()
                .status(true)
                .content(service.getTransmissionHistory(id))
                .build();
        return ResponseEntity.ok(apiResponseDto);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<ApiResponseDto> deleteClaim(@PathVariable Long id, HttpServletRequest request) {
        ApiResponseDto apiResponseDto;
        try {
            UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
            User connectedUser = User.builder().build();

            try {
                connectedUser = authService.getByEmail(collectorDetails.getUsername());
            } catch (Exception e) {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(ErrorResponse.builder().message("Utilisateur introuvable")
                                .title("NOT FOUND EXCEPTION")
                                .build())
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
            }

           
            try {
                service.deleteById(id);
                return ResponseEntity.ok(
                    ApiResponseDto.builder().status(true).content("Réclamation supprimée avec succès.").build()
                    );
            } catch (NotFoundException e) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    ApiResponseDto.builder().status(false).content("Réclamation non trouvée.").build()
                );
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                ApiResponseDto.builder()
                    .status(false)
                    .content(ErrorResponse.builder().title("Erreur").message(e.getMessage()).build())
                    .build()
            );
        }
    }

    @PostMapping("/convert")
    public ResponseEntity<ApiResponseDto> convertClaimToSuggestionOrDenunciation(@RequestBody Map<String, String> body) {
        String code = (body.get("code")).trim();
        Long claimId = Long.valueOf(body.get("claimId"));
        ApiResponseDto apiResponseDto;
        try {
            UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
            User connectedUser = User.builder().build();

            try {
                connectedUser = authService.getByEmail(collectorDetails.getUsername());
            } catch (Exception e) {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(ErrorResponse.builder().message("Utilisateur introuvable")
                                .title("NOT FOUND EXCEPTION")
                                .build())
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
            }

            System.out.println("claimId :" + claimId);
            if (connectedUser.canAffectTreatment() || connectedUser.getAdditionalrole().equals(Role.PILOTE)) {
                if (code.startsWith("rec") || code.startsWith("bot")) {
                    Claim claim = service.getByCode(code);
                    service.convertClaimToDenunciation(claim.getId());

                    apiResponseDto = ApiResponseDto.builder()
                            .status(true)
                            .content("La réclamation a été convertie en dénonciationavec succès.")
                            .build();
                    return ResponseEntity.ok(apiResponseDto);
                } else if (code.startsWith("sug")) {
                    Suggestion suggestion = suggestionServiceImpl.getByCode(code);
                    service.convertClaimToSuggestion(claimId, suggestion.getId());

                    apiResponseDto = ApiResponseDto.builder()
                            .status(true)
                            .content("La réclamation a été convertie en suggestion avec succès.")
                            .build();
                    return ResponseEntity.ok(apiResponseDto);
                } else {
                    apiResponseDto = ApiResponseDto.builder()
                            .status(false)
                            .content(ErrorResponse.builder()
                                    .message("Code inconnu : ni réclamation ni suggestion")
                                    .title("INVALID CODE")
                                    .build())
                            .build();
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
                }
            } else {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                    ApiResponseDto.builder()
                        .status(false)
                        .content("Vous n’êtes pas autorisé à effectuer cette action.")
                        .build()
                );
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                ApiResponseDto.builder()
                    .status(false)
                    .content(ErrorResponse.builder().title("Erreur").message(e.getMessage()).build())
                    .build()
            );
        }
    }

    private ChatDto convertToDto(Chat chat) {
        ChatDto chatDto = modelMapper.map(chat, ChatDto.class);
        if (chat.getMessages() != null && !chat.getMessages().isEmpty()) {
            chatDto.setMessages(chat.getMessages().stream().map(this::convertToDto).collect(Collectors.toList()));
        }

        if (chat.getMembers() != null && !chat.getMembers().isEmpty()) {
            chatDto.setMembers(chat.getMembers().stream().map(this::convertToResponse).collect(Collectors.toList()));
        }

        if (chat.getGuests() != null && !chat.getGuests().isEmpty()) {
            chatDto.setGuests(chat.getGuests().stream().map(this::convertToResponse).collect(Collectors.toList()));
        }

        if (chat.getVote() != null && !chat.getVote().isEmpty()) {
            chatDto.setVote(chat.getVote().stream().map(this::convertToDto).collect(Collectors.toList()));
        }
        return chatDto;
    }

    private MessageDto convertToDto(Message message) {
        MessageDto messageDto = modelMapper.map(message, MessageDto.class);
        if (message.getChat() != null) {
            messageDto.setChatId(message.getChat().getId());
        }
        if (message.getCreatedAt() != null) {
            messageDto.setCreatedAt(Utils.convertLocalDateTimeToStr(message.getCreatedAt()));
        }
        if (message.getLinkedVote() != null) {
            messageDto.setVoteDto(convertToDto(message.getLinkedVote()));
        }

        if (message.isVote()) {
            messageDto.setVote(message.isVote());
        }
        return messageDto;
    }

    private VoteDto convertToDto(Vote vote) {
        VoteDto voteDto = modelMapper.map(vote, VoteDto.class);

        if (vote.getChat() != null) {
            voteDto.setChatId(vote.getChat().getId());
        }
        if (vote.getUserVotes() != null && !vote.getUserVotes().isEmpty()) {
            voteDto.setUserVote(vote.getUserVotes().stream().map(this::convertToDto).collect(Collectors.toList()));
        }
        if (vote.getMessage() != null) {
            voteDto.setMessageId(vote.getMessage().getId());
        }
        return voteDto;
    }

    private UserVoteDto convertToDto(UserVote userVote) {
        UserVoteDto userVoteDto = modelMapper.map(userVote, UserVoteDto.class);
        userVoteDto.setAuthor(this.convertToResponse(userVote.getUser()));
        return userVoteDto;
    }

    private ExistingSolutionDto convertToDto(ExistingSolution solution) {
        ExistingSolutionDto existingSolutionDto = modelMapper.map(solution, ExistingSolutionDto.class);
        if (solution.getObjet() != null) {
            existingSolutionDto.setObjetDto(convertToDto(solution.getObjet()));
        }

        return existingSolutionDto;
    }

    // private MediaResponse convertToResponse(Media media) {
    //     MediaResponse mediaResponse = modelMapper.map(media, MediaResponse.class);
    //     mediaResponse.setSize(media.getSize());
    //     return mediaResponse;
    // }

    private MediaResponse convertToResponse(Media media) {
        MediaResponse mediaResponse = modelMapper.map(media, MediaResponse.class);
        mediaResponse.setSize(media.getSize());
        if (media.getExtraContent() instanceof ExtraContent) {
            mediaResponse.setExtra(modelMapper.map(media.getExtraContent(),
            ExtraContentResponse.class));
        }

        return mediaResponse;
    }

    private MediaResponse convertToResponse(ClaimAudio media) {
        MediaResponse mediaResponse = modelMapper.map(media, MediaResponse.class);
        mediaResponse.setSize(media.getSize());
        return mediaResponse;
    }

    private UserResponse convertToResponse(User user) {
        UserResponse userResponse = modelMapper.map(user, UserResponse.class);
        return userResponse;
    };

    public ClaimDto convertToDto(Claim claim) {
        ClaimDto claimDto = modelMapper.map(claim, ClaimDto.class);
        if (claim.getProduct() != null) {
            claimDto.setProduct(convertToResponse(claim.getProduct()));
        }
        if (claim.getCollectionChannel() != null) {
            claimDto.setCollectionChannel(convertToResponse(claim.getCollectionChannel()));
        }

        if (claim.getObjet() != null) {
            claimDto.setObjet(convertToResponse(claim.getObjet()));
        }

        if (claim.getServicePoint() != null) {
            claimDto.setServicePoint(convertToResponse(claim.getServicePoint()));
        }

        if (claim.getLanguage() != null) {
            claimDto.setLanguage(convertToResponse(claim.getLanguage()));
        }

        if (claim.getCollector() != null) {
            claimDto.setCollector(convertToResponse(claim.getCollector()));
        }

        // List<Media> medias = mediaService.getFileByClaim(claim);
        // if (medias != null && !medias.isEmpty()) {
        //     List<MediaResponse> mediaResponses = medias.stream()
        //         .map(this::convertToResponse)
        //         .collect(Collectors.toList());

        //     claimDto.setMedias(mediaResponses); // Utilise la version DTO (MediaResponse) ici
        // }
        
        if (claim.getSolutions() != null) {
            // System.out.println("Here 10 ");
            claimDto.setSolutionDtos(
                    claim.getSolutions().stream().map(this::convertToDto).collect(Collectors.toList()));
            // System.out.println("Here 11 ");
            Collections.reverse(claimDto.getSolutionDtos());

        }
        
        if (claim.getExtraContents() != null) {
            claimDto.setExtras(claim.getExtraContents().stream().map(this::convertToResponse).filter(Objects::nonNull).collect(Collectors.toList()));
        }
       
        if (claim.getExternalRecourses() != null) {
            claimDto.setExternalRecourses(
                    claim.getExternalRecourses().stream().map(this::convertToResponse).collect(Collectors.toList()));
        }

        if (claim.getReceiptDateTime() != null) {
            claimDto.setReceiptDateTime(claimDto.convertDate(claim.getReceiptDateTime()));
        }

        // if (claim.getCreatedAt() != null) {
        // claimDto.setCreatedAt(claimDto.convertDate(claim.getCreatedAt()));
        // }

        if (claim.getUpdatedAt() != null) {
            claimDto.setUpdatedAt(claimDto.convertDate(claim.getUpdatedAt()));
        }

        if (claim.getOnlineUploadDateTime() != null) {
            claimDto.setOnlineUploadDateTime(claim.getOnlineUploadDateTime().toString());
        }

        if (claim.getSession() != null) {
            claimDto.setSession(convertToDto(claim.getSession()));
        }
        //Date déclenchement de retard de traitement
        if (claim.getObjet() != null && claim.getReceiptDateTime() != null) {
            LocalDateTime calculateDate = echeanceObjet.echeance(claim.getReceiptDateTime(), claim.getObjet().getProcessingTime());
            // calculateDate = calculateDate.minusDays(7);
            if (LocalDateTime.now().isAfter(calculateDate)) {

                Long hoursRetard = LocalDateTime.now().until(calculateDate, ChronoUnit.HOURS);
                Long days = hoursRetard / 24;
                Long hours = hoursRetard % 24;
                if (days == 0) {
                    claimDto.setRetardDay(hours);
                } else {
                    claimDto.setRetardDay(days);
                }
                claimDto.setDeclenchedDate(days + " jr(s) " + hours + " heure(s)");
                
            } else {
                if(claim.getObjet().getProcessingTime() <= 7){
                        Long day = LocalDateTime.now().until((echeanceObjet.echeance(claim.getReceiptDateTime(), claim.getObjet().getProcessingTime())), ChronoUnit.DAYS);
                        if (day == 0) {
                            day = LocalDateTime.now().until((echeanceObjet.echeance(claim.getReceiptDateTime(), claim.getObjet().getProcessingTime())), ChronoUnit.HOURS);
                            claimDto.setDeclenchedDate(day + " heure(s) ");
                            claimDto.setRetardDay(Long.parseLong(""+day));
                        } else {
                            claimDto.setDeclenchedDate(day + " jr(s) ");
                            claimDto.setRetardDay(Long.parseLong(""+day));
                        }
                        
                    }else{
                        claimDto.setDeclenchedDate("-");
                        claimDto.setRetardDay(Long.parseLong(""+(claim.getObjet().getProcessingTime() - 7)));
                    }
                
            }
        }

        if (claim.getDraftSavedAt() != null) {
            claimDto.setDraftSavedAt(claimDto.convertDate(claim.getDraftSavedAt()));
        }

        // if (claim.getAffectedAt() != null) {
        // claimDto.setAffectedAt(claimDto.convertDate(claim.getAffectedAt()));
        // }
        return claimDto;
    }

    private SolutionDto convertToDto(Solution solution) {
        SolutionDto solutionDto = modelMapper.map(solution, SolutionDto.class);
        if (solution.getSatisfactionMeasure() != null) {
            solutionDto.setSatisfactionMeasureDto(convertToDto(solution.getSatisfactionMeasure()));
        }

        if (solution.getAuthor() != null) {
            solutionDto.setAuthor(convertToResponse(solution.getAuthor()));
        }

        if (solution.getApprouver() != null) {
            solutionDto.setApprouver(convertToResponse(solution.getApprouver()));
        }

        if (solution.getUnApprouver() != null) {
            solutionDto.setUnApprouver(convertToResponse(solution.getUnApprouver()));
        }

        return solutionDto;
    }

    private SatisfactionMeasureDto convertToDto(SatisfactionMeasure satisfactionMeasure) {
        SatisfactionMeasureDto satisfactionMeasureDto = modelMapper.map(satisfactionMeasure,
                SatisfactionMeasureDto.class);
        // satisfactionMeasureDto.setMeasurer(convertToResponse(satisfactionMeasure.getMeasurer()));
        if (satisfactionMeasure.getMeasurer() != null) {
            satisfactionMeasureDto.setMeasurer(convertToResponse(satisfactionMeasure.getMeasurer()));
        } else {
            satisfactionMeasureDto.setMeasurer(null); // Optionnel, par défaut en Java c'est null
        }
        return satisfactionMeasureDto;
    }

    private ServicePointResponse convertToResponse(ServicePoint servicepoint1) {
        ServicePointResponse servicePointResponse = modelMapper.map(servicepoint1, ServicePointResponse.class);
        if (servicepoint1 != null) {
            servicePointResponse.setDirectionId(servicepoint1.getDirection_id());
            if (servicepoint1.getDirection_id() != null) {
                spRepository.findById(servicepoint1.getDirection_id())
                    .ifPresent(parent -> servicePointResponse.setDirectionLibelle(parent.getLibelle()));
            }
        }
        return servicePointResponse;
    }

    private ProductResponse convertToResponse(Product product) {
        ProductResponse productResponse = modelMapper.map(product, ProductResponse.class);
        return productResponse;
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

    private ExistingSolutionResponse convertToResponse(ExistingSolution exSolution) {
        ExistingSolutionResponse existingSolutionResponse = modelMapper.map(exSolution, ExistingSolutionResponse.class);
        return existingSolutionResponse;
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
        objetDto.setId(objet.getId());
        return objetDto;
    }

    private LanguageResponse convertToResponse(Language language) {
        LanguageResponse languageResponse = modelMapper.map(language, LanguageResponse.class);
        return languageResponse;
    }

    private CollectionChannelResponse convertToResponse(CollectionChannel collectionChannel) {
        CollectionChannelResponse collectionChannelResponse = modelMapper.map(collectionChannel,
                CollectionChannelResponse.class);
        return collectionChannelResponse;
    }

    private ExternalRecourseResponse convertToResponse(ExternalRecourse externalRecourse) {
        ExternalRecourseResponse externalRecourseResponse = modelMapper.map(externalRecourse,
                ExternalRecourseResponse.class);
        return externalRecourseResponse;
    }

    private ExtraContentResponse convertToResponse(ExtraContent extraContent) {
        if(!extraContent.isFile()){

            ExtraContentResponse extraContentResponse = modelMapper.map(extraContent,
            ExtraContentResponse.class);
            // satisfactionMeasureDto.setMeasurer(convertToResponse(satisfactionMeasure.getMeasurer()));
            return extraContentResponse;
        }else{
            return null;
        }
    }

    @GetMapping("/checkPhone/{phone}")
    public ResponseEntity<ApiResponseDto> checkPhone(@PathVariable String phone)
    {
        ApiResponseDto apiResponseDto;
        UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
        User connectedUser = User.builder().build();
            try {
            connectedUser = authService.getByEmail(collectorDetails.getUsername());
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto
                    .builder()
                    .status(false)
                    .content(ErrorResponse.builder().message("Utilisateur introuvable")
                            .title("NOT FOUND EXCEPTION")
                            .build())
                    .build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
        }

        ServicePoint userAgency = connectedUser.getServicePoint();
        if (userAgency == null) {
            throw new RuntimeException("Utilisateur connecté sans agence assignée");
        }

        
        boolean isPilot = connectedUser.getAdditionalrole() == Role.PILOTE;
        List<Claim> existingClaims = service.checkPhone(phone, userAgency, isPilot);

        PhoneCheckResponseDto content;
        try {
            if (existingClaims != null && !existingClaims.isEmpty()) {
                List<ClaimDto> claimDtos = existingClaims.stream()
                    .sorted((c1, c2) -> c2.getReceiptDateTime().compareTo(c1.getReceiptDateTime()))
                    .map(this::convertToDto)
                    .collect(Collectors.toList());

                content = PhoneCheckResponseDto.builder()
                        .exists(true)
                        .message("Ce numéro est déjà associé à une ou plusieurs réclamations en cours.")
                        .claims(claimDtos)
                        .build();
            } else {
                content = PhoneCheckResponseDto.builder()
                        .exists(false)
                        .message("Aucune réclamation en cours pour ce numéro.")
                        .claims(Collections.emptyList())
                        .build();
            }

            apiResponseDto = ApiResponseDto.builder()
                    .status(true)
                    .content(content)
                    .build();

            return ResponseEntity.ok(apiResponseDto);

        } catch (Exception e) {
            apiResponseDto = ApiResponseDto.builder()
                    .status(false)
                    .content(ErrorResponse.builder()
                            .message("Une erreur est survenue lors de la vérification du numéro de téléphone.")
                            .title("INTERNAL SERVER ERROR")
                            .build())
                    .build();

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(apiResponseDto);
        }
    }
   
    @GetMapping("/checkPhoneCrossAgency/{phone}")
    public ResponseEntity<ApiResponseDto> checkPhoneCrossAgency(@PathVariable String phone) {
        ApiResponseDto apiResponseDto;
        UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        User connectedUser;
        try {
            connectedUser = authService.getByEmail(collectorDetails.getUsername());
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto.builder().status(false)
                    .content(ErrorResponse.builder().message("Utilisateur introuvable").title("NOT FOUND").build()).build();
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
        }
        ServicePoint userAgency = connectedUser.getServicePoint();
        if (userAgency == null) {
            apiResponseDto = ApiResponseDto.builder().status(true)
                    .content(PhoneCheckResponseDto.builder().exists(false).claims(Collections.emptyList()).build()).build();
            return ResponseEntity.ok(apiResponseDto);
        }
        try {
            List<Claim> crossClaims = service.checkPhoneCrossAgency(phone, userAgency);
            PhoneCheckResponseDto content = crossClaims != null && !crossClaims.isEmpty()
                    ? PhoneCheckResponseDto.builder().exists(true)
                        .message("Ce numéro est associé à une réclamation dans une autre agence.")
                        .claims(crossClaims.stream().sorted((a, b) -> b.getReceiptDateTime().compareTo(a.getReceiptDateTime()))
                            .map(this::convertToDto).collect(Collectors.toList())).build()
                    : PhoneCheckResponseDto.builder().exists(false).claims(Collections.emptyList()).build();
            apiResponseDto = ApiResponseDto.builder().status(true).content(content).build();
            return ResponseEntity.ok(apiResponseDto);
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto.builder().status(false)
                    .content(ErrorResponse.builder().message("Erreur lors de la vérification inter-agences.").title("INTERNAL SERVER ERROR").build()).build();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(apiResponseDto);
        }
    }

     @GetMapping("/list/deleted")
    public ResponseEntity<ApiResponseDto> getDeletedClaim() {
        List<TrashDto> allClaimsDtos = service.getAllDeleted();
        // List<ClaimDto> allClaimDtos = allClaims.stream().map(this::convertToDto).collect(Collectors.toList());
        ApiResponseDto apiResponseDto;
        apiResponseDto = ApiResponseDto
                .builder()
                .status(true)
                .content(allClaimsDtos)
                .build();
        return ResponseEntity.ok(apiResponseDto);
    }

    @PostMapping("/delete/soft")
    public ResponseEntity<ApiResponseDto> deleteClaim(@RequestBody ClaimDeleteRequest request, HttpServletRequest request2) {
        ApiResponseDto apiResponseDto;
        try {
            UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
            User connectedUser = User.builder().build();

            try {
                connectedUser = authService.getByEmail(collectorDetails.getUsername());
            } catch (Exception e) {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(ErrorResponse.builder().message("Utilisateur introuvable")
                                .title("NOT FOUND EXCEPTION")
                                .build())
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
            }
            Claim claim = new Claim();
            try {
                claim = service.getByCodeClient(request.getClaimCode());
            } catch (Exception e) {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(ErrorResponse.builder().message("Réclamation non trouvée")
                                .title("NOT FOUND EXCEPTION")
                                .build())
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
            }

            // 🔎 Vérification du statut
            if (claim.getStatus() != ClaimStatus.SAVED) {
                apiResponseDto = ApiResponseDto.builder()
                    .status(false)
                    .content(ErrorResponse.builder()
                            .message("Action non autorisée : la réclamation n'est pas au statut Enregistrée.")
                            .title("INVALID STATUS")
                            .build())
                    .build();
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
            }

            if (connectedUser.getPoste().getHabilitations().contains("H12")) {
                try {
                   
                    // Vérifie que la réclamation n’est pas déjà supprimée
                    if (Boolean.TRUE.equals(claim.isDeleted())) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                            ApiResponseDto.builder()
                                .status(false)
                                .content("Cette réclamation a déjà été supprimée !!!")
                                .build()
                        );
                    }else{
                        service.deleteById(claim,request.getReason(),connectedUser);
                        return ResponseEntity.ok(
                            ApiResponseDto.builder().status(true).content("Réclamation supprimée avec succès.").build()
                        );
                    }
                  
                } catch (NotFoundException e) {
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                        ApiResponseDto.builder().status(false).content("Erreur lors de la suppression.").build()
                    );
                }
            } else {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                    ApiResponseDto.builder()
                        .status(false)
                        .content("Vous n’êtes pas autorisé à effectuer cette action.")
                        .build()
                );
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                ApiResponseDto.builder()
                    .status(false)
                    .content(ErrorResponse.builder().title("Erreur").message(e.getMessage()).build())
                    .build()
            );
        }
    }

    @PostMapping("/restore/{id}")
    public ResponseEntity<ApiResponseDto> restoreClaim(@PathVariable Long id, HttpServletRequest request2) {
        ApiResponseDto apiResponseDto;
        try {
            UserDetails collectorDetails = (UserDetails) SecurityContextHolder.getContext().getAuthentication()
                .getPrincipal();
            User connectedUser = User.builder().build();
             try {
                connectedUser = authService.getByEmail(collectorDetails.getUsername());
            } catch (Exception e) {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(ErrorResponse.builder().message("Utilisateur introuvable")
                                .title("NOT FOUND EXCEPTION")
                                .build())
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
            }
            
            Claim claim = new Claim();
            try {
                claim = service.getById(id);
            } catch (Exception e) {
                apiResponseDto = ApiResponseDto
                        .builder()
                        .status(false)
                        .content(ErrorResponse.builder().message("Réclamation non trouvée")
                                .title("NOT FOUND EXCEPTION")
                                .build())
                        .build();
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponseDto);
            }

            if (connectedUser.getPoste().getHabilitations().contains("H12")) {
                try {
                   
                    // Vérifie que la réclamation n’est pas déjà supprimée
                    if (Boolean.FALSE.equals(claim.isDeleted())) {
                        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                            ApiResponseDto.builder()
                                .status(false)
                                .content("Cette réclamation n'a pas été supprimée !!!")
                                .build()
                        );
                    }else{
                        service.restoreById(id,connectedUser);
                        return ResponseEntity.ok(
                            ApiResponseDto.builder().status(true).content("Réclamation supprimée avec succès.").build()
                        );
                    }
                  
                } catch (NotFoundException e) {
                    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                        ApiResponseDto.builder().status(false).content("Erreur lors de la suppression.").build()
                    );
                }
            } else {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                    ApiResponseDto.builder()
                        .status(false)
                        .content("Vous n’êtes pas autorisé à effectuer cette action.")
                        .build()
                );
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                ApiResponseDto.builder()
                    .status(false)
                    .content(ErrorResponse.builder().title("Erreur").message(e.getMessage()).build())
                    .build()
            );
        }
    }

    // ── Solutions sauvegardées (plusieurs versions, réservées à leur auteur) ─────────────────────────
    private User utilisateurConnecte() throws Exception {
        UserDetails details = (UserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return authService.getByEmail(details.getUsername());
    }

    private java.util.Map<String, Object> versionDto(com.sicmagroup.gpr.domain.model.BrouillonSolution b) {
        java.util.Map<String, Object> m = new java.util.HashMap<>();
        m.put("id", b.getId());
        m.put("contenu", b.getContenu());
        m.put("commentaire", b.getCommentaire());
        m.put("createdAt", b.getCreatedAt() != null ? b.getCreatedAt().toString() : null);
        return m;
    }

    private ResponseEntity<ApiResponseDto> erreurBrouillon(Exception e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponseDto.builder().status(false)
                .content(ErrorResponse.builder().title("Solutions sauvegardées").message(e.getMessage()).build()).build());
    }

    @GetMapping("/{id}/brouillons")
    public ResponseEntity<ApiResponseDto> listerBrouillons(@PathVariable Long id) {
        try {
            User user = utilisateurConnecte();
            List<Object> versions = brouillonSolutionService.lister(id, user.getId()).stream()
                    .map(this::versionDto).collect(Collectors.toList());
            return ResponseEntity.ok(ApiResponseDto.builder().status(true).content(versions).build());
        } catch (Exception e) {
            return erreurBrouillon(e);
        }
    }

    @PostMapping("/{id}/brouillons")
    public ResponseEntity<ApiResponseDto> ajouterBrouillon(@PathVariable Long id, @RequestBody ClaimDraftRequest request) {
        try {
            User user = utilisateurConnecte();
            com.sicmagroup.gpr.domain.model.BrouillonSolution b = brouillonSolutionService.ajouter(id, user.getId(),
                    request.getDraftSolution(), request.getDraftCommentaire());
            return ResponseEntity.ok(ApiResponseDto.builder().status(true).content(versionDto(b)).build());
        } catch (Exception e) {
            return erreurBrouillon(e);
        }
    }

    @DeleteMapping("/brouillons/{brouillonId}")
    public ResponseEntity<ApiResponseDto> supprimerBrouillon(@PathVariable Long brouillonId) {
        try {
            User user = utilisateurConnecte();
            brouillonSolutionService.supprimer(brouillonId, user.getId());
            return ResponseEntity.ok(ApiResponseDto.builder().status(true).content("Solution sauvegardée supprimée").build());
        } catch (Exception e) {
            return erreurBrouillon(e);
        }
    }

    @PutMapping("/{id}/draft")
    public ResponseEntity<ApiResponseDto> saveDraft(
            @PathVariable Long id,
            @RequestBody ClaimDraftRequest request) {
        ApiResponseDto apiResponseDto;
        try {
            Claim claim = service.saveDraft(id, request);
            apiResponseDto = ApiResponseDto.builder()
                    .status(true)
                    .content(convertToDto(claim))
                    .build();
            return ResponseEntity.ok(apiResponseDto);
        } catch (Exception e) {
            apiResponseDto = ApiResponseDto.builder()
                    .status(false)
                    .content(ErrorResponse.builder().message(e.getMessage()).title("DRAFT SAVE ERROR").build())
                    .build();
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponseDto);
        }
    }

}


