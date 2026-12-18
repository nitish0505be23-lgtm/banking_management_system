package com.banking.banking_transaction_system.user.profile.repository;

import com.banking.banking_transaction_system.user.profile.entity.UserProfilePhoto;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserProfilePhotoRepository extends JpaRepository<UserProfilePhoto, Long> {
}
