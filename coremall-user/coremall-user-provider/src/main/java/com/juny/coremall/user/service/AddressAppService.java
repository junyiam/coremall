package com.juny.coremall.user.service;


import com.juny.coremall.user.infrastructure.id.SnowflakeIdGenerator;
import com.juny.coremall.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 *
 * Created by jun.Y on 2026/12/15
 */
@Service
@RequiredArgsConstructor
public class AddressAppService {

    private static final long MAX_ADDRESS_COUNT = 20;

    private final UserRepository userRepository;
    private final SnowflakeIdGenerator idGen;




}
