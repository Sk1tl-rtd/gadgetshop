package com.ua.gadgetshop.repository;

import com.ua.gadgetshop.domain.Gadget;
import java.util.List;
import java.util.Optional;

/** Контракт сховища гаджетів. Сервіс залежить лише від цього інтерфейсу (DIP). */
public interface GadgetRepository {
    List<Gadget> findAll();
    List<Gadget> findByCategory(String category);
    Optional<Gadget> findById(Long id);
    Gadget save(Gadget gadget);
    boolean deleteById(Long id);
}
