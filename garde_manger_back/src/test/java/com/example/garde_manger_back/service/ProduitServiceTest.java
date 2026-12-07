package com.example.garde_manger_back.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import com.example.garde_manger_back.dto.ProduitDTO;
import com.example.garde_manger_back.entity.Compte;
import com.example.garde_manger_back.entity.Produit;
import com.example.garde_manger_back.repository.CompteRepository;
import com.example.garde_manger_back.repository.ProduitRepository;

@ExtendWith(MockitoExtension.class)
public class ProduitServiceTest {

    @Mock
    private ProduitRepository produitRepository;

    @Mock
    private CompteRepository compteRepository;

    @InjectMocks
    private ProduitService produitService;

    private Compte compte;
    private Produit produit;

    @BeforeEach
    void setUp() {
        compte = new Compte();
        compte.setNom("Martin");

        produit = new Produit();
        produit.setLibelle("Lait");
        produit.setMarque("Bio");
        produit.setType("Frais");
        produit.setEtat("Ouvert");
        produit.setProprietaire(compte);
    }

    @Test
    void getAllProduits_retourneLesProduitsTriesParId() {
        List<Produit> produits = List.of(produit);
        when(produitRepository.findAll(Sort.by(Sort.Direction.ASC, "id")))
                .thenReturn(produits);

        List<Produit> resultat = produitService.getAllProduits();

        assertSame(produits, resultat);
        verify(produitRepository).findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Test
    void getProduitById_retourneLeProduitExistant() {
        when(produitRepository.findById(7)).thenReturn(Optional.of(produit));

        Produit resultat = produitService.getProduitById(7);

        assertSame(produit, resultat);
    }

    @Test
    void getProduitById_produitAbsent_declencheUneErreur() {
        when(produitRepository.findById(7)).thenReturn(Optional.empty());

        RuntimeException erreur = assertThrows(
                RuntimeException.class,
                () -> produitService.getProduitById(7)
        );

        assertEquals("Produit introuvable", erreur.getMessage());
    }

    @Test
    void createProduit_creeEtAssocieLeProduitAuCompte() {
        ProduitDTO dto = new ProduitDTO();
        dto.setLibelle("Tomates");
        dto.setMarque("Locale");
        dto.setType("Légume");
        dto.setEtat("Neuf");
        dto.setDateConsommation(LocalDate.of(2026, 12, 8));
        dto.setDatePeremption(LocalDate.of(2026, 12, 15));
        dto.setProprietaireId(12);

        when(compteRepository.findById(12)).thenReturn(Optional.of(compte));
        when(produitRepository.save(any(Produit.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Produit resultat = produitService.createProduit(dto);

        assertEquals("Tomates", resultat.getLibelle());
        assertEquals("Locale", resultat.getMarque());
        assertEquals("Légume", resultat.getType());
        assertEquals("Neuf", resultat.getEtat());
        assertEquals(LocalDate.of(2026, 12, 8), resultat.getDateConsommation());
        assertEquals(LocalDate.of(2026, 12, 15), resultat.getDatePeremption());
        assertSame(compte, resultat.getProprietaire());

        ArgumentCaptor<Produit> produitSauve = ArgumentCaptor.forClass(Produit.class);
        verify(produitRepository).save(produitSauve.capture());
        assertEquals("Tomates", produitSauve.getValue().getLibelle());
    }

    @Test
    void createProduit_compteAbsent_declencheUneErreurSansSauvegarder() {
        ProduitDTO dto = new ProduitDTO();
        dto.setLibelle("Tomates");
        dto.setProprietaireId(12);
        when(compteRepository.findById(12)).thenReturn(Optional.empty());

        RuntimeException erreur = assertThrows(
                RuntimeException.class,
                () -> produitService.createProduit(dto)
        );

        assertEquals("Compte introuvable", erreur.getMessage());
        verifyNoInteractions(produitRepository);
    }

    @Test
    void modifierProduit_metAJourLesChampsFournisEtLeProprietaire() {
        Compte nouveauCompte = new Compte();
        ProduitDTO dto = new ProduitDTO();
        dto.setLibelle("Lait sans lactose");
        dto.setProprietaireId(15);

        when(produitRepository.findById(7)).thenReturn(Optional.of(produit));
        when(compteRepository.findById(15)).thenReturn(Optional.of(nouveauCompte));
        when(produitRepository.save(produit)).thenReturn(produit);

        Produit resultat = produitService.modifierProduit(7, dto);

        assertSame(produit, resultat);
        assertEquals("Lait sans lactose", produit.getLibelle());
        assertEquals("Bio", produit.getMarque());
        assertSame(nouveauCompte, produit.getProprietaire());
        verify(produitRepository).save(produit);
    }

    @Test
    void modifierProduit_produitAbsent_declencheUneErreur() {
        when(produitRepository.findById(7)).thenReturn(Optional.empty());

        RuntimeException erreur = assertThrows(
                RuntimeException.class,
                () -> produitService.modifierProduit(7, new ProduitDTO())
        );

        assertEquals("Produit introuvable", erreur.getMessage());
    }

    @Test
    void deleteProduit_transmetLaSuppressionAuRepository() {
        produitService.deleteProduit(7);

        verify(produitRepository).deleteById(7);
    }
}
