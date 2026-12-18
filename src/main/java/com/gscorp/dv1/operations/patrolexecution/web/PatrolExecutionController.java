package com.gscorp.dv1.operations.patrolexecution.web;

import java.util.UUID;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/private/patrol-executions")
@RequiredArgsConstructor
public class PatrolExecutionController {

    @GetMapping("/schedule-execute/{patrolScheduleExternalId}")
    public String getSchedulePatrolExecution (
            @PathVariable UUID patrolScheduleExternalId,
            Model model
        ){
        model.addAttribute("patrolScheduleExternalId", patrolScheduleExternalId);
        return "private/patrol-executions/views/patrol-execution-view";
    }

    @Controller
    @RequestMapping("/private/patrol-executions")
    public class PatrolExecutionViewController {

        @GetMapping("/run")
        public String run() {
            return "private/patrols/mobile/patrol-run";   // el nombre de tu plantilla
        }
    }






}
