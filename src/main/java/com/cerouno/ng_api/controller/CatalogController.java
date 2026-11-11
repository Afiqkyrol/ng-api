package com.cerouno.ng_api.controller;

import com.cerouno.ng_api.constant.AppConstants;
import com.cerouno.ng_api.engine.SoulWeaponCatalog;
import com.cerouno.ng_api.engine.StartingSkillCatalog;
import com.cerouno.ng_api.utility.ResponseBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/catalog")
public class CatalogController {

    @GetMapping("/startingSkills")
    public ResponseEntity<?> startingSkills() {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, StartingSkillCatalog.all());
    }

    @GetMapping("/startingWeapons")
    public ResponseEntity<?> startingWeapons() {
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, SoulWeaponCatalog.all());
    }
}
