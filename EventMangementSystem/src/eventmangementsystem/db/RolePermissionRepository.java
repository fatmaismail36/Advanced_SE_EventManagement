/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package eventmangementsystem.db;

/**
 *
 * @author DELL
 */



import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;

import java.util.ArrayList;
import java.util.List;
import org.bson.Document;

public class RolePermissionRepository {

    private final MongoCollection<Document> userRoles;
    private final MongoCollection<Document> rolePermissions;

    // Actual application collections
    public RolePermissionRepository() {

        this(DatabaseManager.get().shared(),
                "user_roles",
                "role_permissions");
    }

    // Custom collections for independent testing
    public RolePermissionRepository(
            MongoDatabase database,
            String userRoleCollection,
            String rolePermissionCollection) {

        this.userRoles =
                database.getCollection(userRoleCollection);

        this.rolePermissions =
                database.getCollection(rolePermissionCollection);

        userRoles.createIndex(
                Indexes.ascending("roles"));
    }

    // Initialize a role without overwriting existing permissions
    public void initializeRole(
            String role, List<String> permissions) {

        rolePermissions.updateOne(
                Filters.eq("_id", role),
                Updates.setOnInsert(
                        "permissions",
                        new ArrayList<>(permissions)),
                new UpdateOptions().upsert(true));
    }

    // Assign one or multiple roles atomically
    public void assignRoles(
            String userId, List<String> roles) {

        userRoles.updateOne(
                Filters.eq("_id", userId),
                Updates.addEachToSet(
                        "roles", new ArrayList<>(roles)),
                new UpdateOptions().upsert(true));
    }

    // Remove a particular role
    public boolean removeRole(
            String userId, String role) {

        return userRoles.updateOne(
                Filters.eq("_id", userId),
                Updates.pull("roles", role))
                .getModifiedCount() == 1;
    }

    // Retrieve roles assigned to a user
    public List<String> findUserRoles(String userId) {

        Document document = userRoles.find(
                Filters.eq("_id", userId)).first();

        if (document == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(
                document.getList("roles", String.class));
    }

    // Retrieve users assigned to a role
    public List<String> findUsersByRole(String role) {

        List<String> users = new ArrayList<>();

        for (Document document :
                userRoles.find(Filters.eq("roles", role))) {

            users.add(document.getString("_id"));
        }

        return users;
    }

    // Retrieve permissions for a role
    public List<String> findRolePermissions(String role) {

        Document document = rolePermissions.find(
                Filters.eq("_id", role)).first();

        if (document == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(
                document.getList(
                        "permissions", String.class));
    }

    // Add a permission without duplication
    public boolean grantPermission(
            String role, String permission) {

        return rolePermissions.updateOne(
                Filters.eq("_id", role),
                Updates.addToSet(
                        "permissions", permission))
                .getMatchedCount() == 1;
    }

    // Remove an existing permission
    public boolean revokePermission(
            String role, String permission) {

        return rolePermissions.updateOne(
                Filters.eq("_id", role),
                Updates.pull(
                        "permissions", permission))
                .getModifiedCount() == 1;
    }
}
