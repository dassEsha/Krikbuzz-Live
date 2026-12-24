package com.krikbuzz.backend.service;


import org.springframework.stereotype.Component;

/** Shared by the simulator and predictions so a prediction cannot slip in while a ball is being saved. */
@Component
public class MatchLock {}

