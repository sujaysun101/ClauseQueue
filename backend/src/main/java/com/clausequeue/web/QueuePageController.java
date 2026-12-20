package com.clausequeue.web;

import com.clausequeue.matter.MatterState;
import com.clausequeue.matter.QueueService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Server-rendered queue board (Thymeleaf). Pages are the primary interface. */
@Controller
public class QueuePageController {

    private final QueueService queue;

    public QueuePageController(QueueService queue) {
        this.queue = queue;
    }

    @GetMapping("/queue")
    public String queue(Model model) {
        model.addAttribute("queued", queue.byState(MatterState.QUEUED));
        model.addAttribute("claimed", queue.byState(MatterState.CLAIMED));
        model.addAttribute("inReview", queue.byState(MatterState.IN_REVIEW));
        return "queue";
    }
}
