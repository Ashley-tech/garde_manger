package com.example.garde_manger_back.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.garde_manger_back.dto.CompteDTO;
import com.example.garde_manger_back.entity.Compte;
import com.example.garde_manger_back.repository.CompteRepository;
import com.example.garde_manger_back.repository.ProduitRepository;

@ExtendWith(MockitoExtension.class)
public class CompteServiceTest {

    @Mock
    private CompteRepository compteRepository;

    @Mock
    private ProduitRepository produitRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private CompteService compteService;

    private Compte compte;

    @BeforeEach
    void setUp() {
        compte = new Compte();
        compte.setNom("Martin");
        compte.setEmail("martin@example.com");
        compte.setMdpCrypted("hash-secret");
    }

    @Test
    void getCompteById_retourneLeCompteExistant() {
        when(compteRepository.findById(42)).thenReturn(Optional.of(compte));

        Compte resultat = compteService.getCompteById(42);

        assertSame(compte, resultat);
        verify(compteRepository).findById(42);
    }

    @Test
    void getCompteById_compteAbsent_declencheUneErreur() {
        when(compteRepository.findById(42)).thenReturn(Optional.empty());

        RuntimeException erreur = assertThrows(
                RuntimeException.class,
                () -> compteService.getCompteById(42)
        );

        assertEquals("Compte introuvable", erreur.getMessage());
    }

    @Test
    void getProduitsByCompte_compteExistantRetourneSesProduits() {
        when(compteRepository.existsById(42)).thenReturn(true);
        when(produitRepository.findByProprietaireId(42, Sort.by(Sort.Direction.ASC, "id")))
                .thenReturn(List.of());

        List<?> resultat = compteService.getProduitsByCompte(42);

        assertEquals(List.of(), resultat);
        verify(produitRepository).findByProprietaireId(
                42,
                Sort.by(Sort.Direction.ASC, "id")
        );
    }

    @Test
    void getProduitsByCompte_compteAbsent_declencheUneErreur() {
        when(compteRepository.existsById(42)).thenReturn(false);

        RuntimeException erreur = assertThrows(
                RuntimeException.class,
                () -> compteService.getProduitsByCompte(42)
        );

        assertEquals("Compte introuvable", erreur.getMessage());
    }

    @Test
    void connexion_motDePasseValideRetourneLeCompte() {
        when(compteRepository.findByEmail("martin@example.com")).thenReturn(Optional.of(compte));
        when(passwordEncoder.matches("secret", "hash-secret")).thenReturn(true);

        Compte resultat = compteService.connexion("martin@example.com", "secret");

        assertSame(compte, resultat);
    }

    @Test
    void connexion_motDePasseInvalide_declencheUneErreur() {
        when(compteRepository.findByEmail("martin@example.com")).thenReturn(Optional.of(compte));
        when(passwordEncoder.matches("incorrect", "hash-secret")).thenReturn(false);

        RuntimeException erreur = assertThrows(
                RuntimeException.class,
                () -> compteService.connexion("martin@example.com", "incorrect")
        );

        assertEquals("Email ou mot de passe incorrect", erreur.getMessage());
    }

    @Test
    void modifierCompte_metAJourLeNomEtEncodeLeNouveauMotDePasse() {
        CompteDTO dto = new CompteDTO();
        dto.setNom("Durand");
        dto.setMdp("nouveau-secret");

        when(compteRepository.findById(42)).thenReturn(Optional.of(compte));
        when(passwordEncoder.encode("nouveau-secret")).thenReturn("nouveau-hash");
        when(compteRepository.save(compte)).thenReturn(compte);

        Compte resultat = compteService.modifierCompte(42, dto);

        assertSame(compte, resultat);
        assertEquals("Durand", compte.getNom());
        assertEquals("nouveau-secret", compte.getMdp());
        assertEquals("nouveau-hash", compte.getMdpCrypted());
        verify(compteRepository).save(compte);
    }

    @Test
    void deleteCompte_supprimeDAbordLesProduitsPuisLeCompte() {
        when(compteRepository.existsById(42)).thenReturn(true);

        compteService.deleteCompte(42);

        InOrder ordre = inOrder(produitRepository, compteRepository);
        ordre.verify(produitRepository).deleteByProprietaireId(42);
        ordre.verify(compteRepository).deleteById(42);
    }
}
