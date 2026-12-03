package com.ua.gadgetshop.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ua.gadgetshop.domain.Gadget;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Тести шару репозиторію (зріз @DataJpaTest) проти РЕАЛЬНОГО PostgreSQL у контейнері.
 * replace = NONE вимикає підміну на вбудовану БД. Liquibase створює схему, FTS-колонку й тригер.
 * Кожен тест транзакційний і відкочується; стартовий сід прибирається в @BeforeEach,
 * тож тест бачить лише ті дані, які створив сам, і не покладається на конкретні id.
 */
@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class GadgetRepositoryDataJpaTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    GadgetJpaRepository repository;

    @Autowired
    TestEntityManager em;

    @Autowired
    EntityManagerFactory emf;

    @BeforeEach
    void cleanSeed() {
        repository.deleteAllInBatch();   // specs видаляються каскадом у БД (ON DELETE CASCADE)
    }

    private Gadget persist(String name, String brand, String category, String price, String description,
                           String... specs) {
        return em.persistAndFlush(new Gadget(null, name, brand, category, new BigDecimal(price), 2023,
                description, List.of(specs)));
    }

    private static List<String> names(List<Gadget> gadgets) {
        return gadgets.stream().map(Gadget::getName).toList();
    }

    // ---------- Повнотекстовий пошук ----------

    @Test
    void search_findsByWord_notSubstring() {
        persist("Nothing Phone 2", "Nothing", "smartphone", "100.00", "Смартфон");
        persist("Smartphone stand", "Ugreen", "accessory", "100.00", "Підставка");

        // «phone» — окреме слово лише в першій назві; у «Smartphone» це підрядок, і він НЕ збігається
        assertThat(names(repository.searchFullText("phone"))).containsExactly("Nothing Phone 2");
    }

    @Test
    void search_multipleWords_narrowResult() {
        persist("Galaxy Buds2 Pro", "Samsung", "audio", "100.00", "Навушники");
        persist("Galaxy Tab S9", "Samsung", "tablet", "100.00", "Планшет");

        assertThat(repository.searchFullText("galaxy")).hasSize(2);
        assertThat(names(repository.searchFullText("galaxy tablet"))).containsExactly("Galaxy Tab S9");
        assertThat(repository.searchFullText("galaxy laptop")).isEmpty();
    }

    @Test
    void search_isCaseInsensitive_andSearchesDescription() {
        persist("Pixel 8", "Google", "smartphone", "100.00", "Камера з нічним режимом");

        assertThat(repository.searchFullText("PIXEL")).hasSize(1);
        assertThat(repository.searchFullText("нічним")).hasSize(1);
    }

    @Test
    void search_ranksMoreRelevantFirst() {
        // Слово лише в описі (вага C)
        persist("E-reader Basic", "Generic", "ereader", "100.00", "Дешевша альтернатива kindle");
        // Слово в назві (вага A) — має бути вище
        persist("Kindle Oasis", "Amazon", "ereader", "100.00", "Рідер з кнопками");

        assertThat(names(repository.searchFullText("kindle"))).containsExactly("Kindle Oasis", "E-reader Basic");
    }

    @Test
    void trigger_recalculatesVectorOnUpdate() {
        Gadget g = persist("Oldname Speaker", "JBL", "audio", "100.00", "Колонка");
        assertThat(repository.searchFullText("oldname")).hasSize(1);

        g.setName("Newname Speaker");
        em.flush();   // UPDATE → тригер BEFORE UPDATE перераховує search_vector

        assertThat(repository.searchFullText("oldname")).isEmpty();
        assertThat(repository.searchFullText("newname")).hasSize(1);
    }

    // ---------- Пагінація й сортування ----------

    @Test
    void page_returnsRequestedSize_withMetadata() {
        for (int i = 1; i <= 25; i++) {
            persist("Gadget " + i, "Brand", "audio", String.valueOf(100 + i), "Опис");
        }

        Page<Gadget> page = repository.findAll(PageRequest.of(0, 10));

        assertThat(page.getContent()).hasSize(10);
        assertThat(page.getTotalElements()).isEqualTo(25);
        assertThat(page.getTotalPages()).isEqualTo(3);
        assertThat(repository.findAll(PageRequest.of(2, 10)).getContent()).hasSize(5);
    }

    @Test
    void page_sortsByPriceDesc() {
        persist("Cheap", "A", "audio", "100.00", "");
        persist("Expensive", "B", "audio", "900.00", "");
        persist("Middle", "C", "audio", "500.00", "");

        Page<Gadget> page = repository.findAll(PageRequest.of(0, 10, Sort.by("price").descending()));

        assertThat(names(page.getContent())).containsExactly("Expensive", "Middle", "Cheap");
    }

    // ---------- Фільтри ----------

    @Test
    void derivedQuery_filtersByCategoryIgnoringCase() {
        persist("Buds", "A", "audio", "100.00", "");
        persist("Speaker", "B", "AUDIO", "100.00", "");
        persist("Phone", "C", "smartphone", "100.00", "");

        Page<Gadget> page = repository.findByCategoryIgnoreCase("Audio", PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void queryFilter_appliesOnlyGivenParameters() {
        persist("iPhone", "Apple", "smartphone", "40000.00", "");
        persist("iPad", "Apple", "tablet", "30000.00", "");
        persist("Galaxy", "Samsung", "smartphone", "35000.00", "");
        PageRequest all = PageRequest.of(0, 10, Sort.by("price"));

        // усі параметри null — фільтр не звужує
        assertThat(repository.filter(null, null, null, all).getTotalElements()).isEqualTo(3);
        // лише бренд (шаблон будує адаптер: "%app%")
        assertThat(names(repository.filter("%app%", null, null, all).getContent())).containsExactly("iPad", "iPhone");
        // бренд + діапазон ціни
        assertThat(names(repository.filter("%app%", new BigDecimal("35000"), null, all).getContent()))
                .containsExactly("iPhone");
        // лише діапазон ціни
        assertThat(names(repository.filter(null, new BigDecimal("31000"), new BigDecimal("39000"), all).getContent()))
                .containsExactly("Galaxy");
    }

    // ---------- N+1 ----------

    private Statistics freshStatistics() {
        em.clear();   // порожній контекст: нічого не береться з кешу першого рівня
        Statistics stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        return stats;
    }

    @Test
    void nPlusOne_lazySpecs_givesOnePlusNQueries() {
        for (int i = 1; i <= 5; i++) {
            persist("Gadget " + i, "Brand", "audio", "100.00", "", "spec-" + i);
        }
        Statistics stats = freshStatistics();

        List<Gadget> list = repository.findAll(Sort.by("id"));
        list.forEach(g -> g.getSpecs().size());   // торкаємось лінивої колекції кожного рядка

        assertThat(stats.getPrepareStatementCount()).isEqualTo(1 + 5);   // 1 (список) + N (specs)
    }

    @Test
    void entityGraph_loadsSpecsInSingleQuery() {
        List<Long> ids = new java.util.ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            ids.add(persist("Gadget " + i, "Brand", "audio", "100.00", "", "spec-" + i, "extra").getId());
        }
        Statistics stats = freshStatistics();

        List<Gadget> list = repository.findByIdInOrderByIdAsc(ids);
        list.forEach(g -> assertThat(g.getSpecs()).hasSize(2));

        assertThat(list).hasSize(5);
        assertThat(stats.getPrepareStatementCount()).isEqualTo(1);   // один SELECT з LEFT JOIN
    }

    @Test
    void cardPage_doesNotTouchSpecs_singleSelectPlusCount() {
        for (int i = 1; i <= 15; i++) {
            persist("Gadget " + i, "Brand", "audio", "100.00", "", "spec");
        }
        Statistics stats = freshStatistics();

        Page<Gadget> page = repository.findAll(PageRequest.of(0, 10));
        page.forEach(g -> g.getName());   // картці потрібні лише прості поля

        assertThat(stats.getPrepareStatementCount()).isEqualTo(2);   // сторінка + count
    }
}
