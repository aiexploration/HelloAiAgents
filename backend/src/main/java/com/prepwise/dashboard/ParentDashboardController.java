package com.prepwise.dashboard;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import com.prepwise.account.ParentAccount;
import com.prepwise.account.ParentAccountRepository;
import com.prepwise.child.Child;
import com.prepwise.child.ChildRepository;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Shows the signed-in parent their own children.
 */
@RestController
class ParentDashboardController {

	private final ParentAccountRepository parents;

	private final ChildRepository children;

	ParentDashboardController(ParentAccountRepository parents, ChildRepository children) {
		this.parents = parents;
		this.children = children;
	}

	@GetMapping("/api/parent/dashboard")
	ParentDashboard dashboard(Authentication authentication) {
		Optional<ParentAccount> parent = this.parents.findByEmail(authentication.getName());
		return new ParentDashboard(parent.map(this::childrenOf).orElseGet(Collections::emptyList));
	}

	private List<ChildSummary> childrenOf(ParentAccount parent) {
		List<Child> own = this.children.findByParentIdOrderByIdAsc(parent.getId());
		return own.stream().map(ChildSummary::of).toList();
	}

	/**
	 * The parent dashboard.
	 */
	record ParentDashboard(List<ChildSummary> children) {

	}

	/**
	 * A child as the parent dashboard shows them.
	 */
	record ChildSummary(String nickname, int yearGroup) {

		static ChildSummary of(Child child) {
			return new ChildSummary(child.getNickname(), child.getYearGroup());
		}

	}

}
