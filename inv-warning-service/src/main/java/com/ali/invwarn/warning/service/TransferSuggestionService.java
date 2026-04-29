package com.ali.invwarn.warning.service;

import com.ali.invwarn.warning.entity.TransferSuggestion;

public interface TransferSuggestionService {
    TransferSuggestion accept(Long id);

    TransferSuggestion reject(Long id);
}
