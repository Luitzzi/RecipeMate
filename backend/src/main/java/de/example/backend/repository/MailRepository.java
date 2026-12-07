package de.example.backend.repository;

import de.example.backend.entity.mail.MailEntity;
import de.example.backend.repository.fragments.PersistFragment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MailRepository extends JpaRepository<MailEntity, Long>, PersistFragment<MailEntity> {
}
