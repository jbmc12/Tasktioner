package com.tasktioner.task.category;

/**
 * A category as sent to the clients, with how many tasks use it.
 *
 * @param id        category id
 * @param name      display name
 * @param image     picture key
 * @param taskCount number of the user's tasks linked to this category
 */
public record CategoryResponse(Long id, String name, String image, long taskCount) {

    /**
     * Copies an entity into a response.
     *
     * @param category  the entity
     * @param taskCount how many tasks are linked to it
     * @return the response record
     */
    public static CategoryResponse from(Category category, long taskCount) {
        return new CategoryResponse(category.getId(), category.getName(), category.getImage(), taskCount);
    }
}
