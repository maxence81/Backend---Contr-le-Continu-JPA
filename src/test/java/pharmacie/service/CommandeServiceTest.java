package pharmacie.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pharmacie.dao.CommandeRepository;
import pharmacie.dao.LigneRepository;
import pharmacie.dao.MedicamentRepository;

@SpringBootTest
@Transactional // Rollback after each test
class CommandeServiceTest {

    @Autowired
    private CommandeService service;

    @Autowired
    private CommandeRepository commandeDao;

    @Autowired
    private MedicamentRepository medicamentDao;

    @Autowired
    private LigneRepository ligneDao;

    // Constants from test_data.sql
    private static final int CMD_ENVOYEE = 99999;
    private static final int CMD_NON_ENVOYEE = 99998;

    private static final int MED_DISPO_STOCK_100 = 93;
    private static final int MED_INDISPO = 97;
    private static final int MED_EN_COMMANDE = 98;
    private static final int MED_STOCK_JUSTE = 99;

    @Test
    void testAjouterLigneNominal() {
        var ligne = service.ajouterLigne(CMD_NON_ENVOYEE, MED_DISPO_STOCK_100, 10);

        assertNotNull(ligne.getId());
        assertEquals(10, ligne.getQuantite());
        assertEquals(MED_DISPO_STOCK_100, ligne.getMedicament().getReference());
        assertEquals(CMD_NON_ENVOYEE, ligne.getCommande().getNumero());

        var med = medicamentDao.findById(MED_DISPO_STOCK_100).orElseThrow();
        assertEquals(10, med.getUnitesCommandees());
    }

    @Test
    void testAjouterLigneFusion() {
        var ligne = service.ajouterLigne(CMD_NON_ENVOYEE, MED_EN_COMMANDE, 2);

        assertEquals(18, ligne.getQuantite());
        var med = medicamentDao.findById(MED_EN_COMMANDE).orElseThrow();
        assertEquals(22, med.getUnitesCommandees());
    }

    @Test
    void testAjouterLigneCommandeEnvoyee() {
        assertThrows(IllegalStateException.class, () -> {
            service.ajouterLigne(CMD_ENVOYEE, MED_DISPO_STOCK_100, 5);
        });
    }

    @Test
    void testAjouterLigneMedicamentIndisponible() {
        assertThrows(IllegalStateException.class, () -> {
            service.ajouterLigne(CMD_NON_ENVOYEE, MED_INDISPO, 5);
        });
    }

    @Test
    void testAjouterLigneStockInsuffisant() {
        assertThrows(IllegalStateException.class, () -> {
            service.ajouterLigne(CMD_NON_ENVOYEE, MED_DISPO_STOCK_100, 101);
        });
    }

    @Test
    void testSupprimerLigne() {
        var ligne = service.ajouterLigne(CMD_NON_ENVOYEE, MED_DISPO_STOCK_100, 5);
        int idLigne = ligne.getId();

        var medAvant = medicamentDao.findById(MED_DISPO_STOCK_100).orElseThrow();
        assertEquals(5, medAvant.getUnitesCommandees());

        service.supprimerLigne(idLigne);

        assertTrue(ligneDao.findById(idLigne).isEmpty());

        var medApres = medicamentDao.findById(MED_DISPO_STOCK_100).orElseThrow();
        assertEquals(0, medApres.getUnitesCommandees());
    }

    @Test
    void testSupprimerLigneCommandeEnvoyee() {
        var ligne = ligneDao.findByCommandeNumero(CMD_ENVOYEE).get(0);

        assertThrows(IllegalStateException.class, () -> {
            service.supprimerLigne(ligne.getId());
        });
    }

    @Test
    void testEnregistreExpedition() {
        var commandeExpediee = service.enregistreExpedition(CMD_NON_ENVOYEE);

        assertNotNull(commandeExpediee.getEnvoyeele());
        assertEquals(LocalDate.now(), commandeExpediee.getEnvoyeele());

        var med = medicamentDao.findById(MED_EN_COMMANDE).orElseThrow();
        assertEquals(10, med.getUnitesEnStock());
        assertEquals(4, med.getUnitesCommandees());
    }

    @Test
    void testEnregistreExpeditionDejaEnvoyee() {
        assertThrows(IllegalStateException.class, () -> {
            service.enregistreExpedition(CMD_ENVOYEE);
        });
    }
}
