package com.prepwise.child;

import java.util.List;

import org.springframework.data.repository.Repository;

/**
 * Finds the children that belong to a parent account.
 */
public interface ChildRepository extends Repository<Child, Long> {

	List<Child> findByParentIdOrderByIdAsc(Long parentId);

}
