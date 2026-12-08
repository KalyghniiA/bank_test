package org.example.repository;

import org.example.exceptions.RepositoryException;
import org.example.exceptions.RepositoryItemExistsException;
import org.example.exceptions.SQLTransactionException;
import org.example.model.TransferTemplate;
import org.example.util.transaction_manager.ConnectionHolder;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@org.springframework.stereotype.Repository
public class JDBCTemplateRepository implements TemplateRepository<UUID, TransferTemplate> {
    @Override
    public void save(UUID uuid, TransferTemplate item) {
        String sql = """
                insert into transfer_templates
                    (id, template_name, person_id, account_from_id, account_to_id, amount, description)
                values(?, ?, ?, ?, ?, ?, ?);
                """;
        try (PreparedStatement ps = ConnectionHolder.get().prepareStatement(sql)) {
            ps.setObject(1, uuid);
            ps.setString(2, item.getName());
            ps.setObject(3, item.getPersonId());
            ps.setObject(4, item.getAccountFromId());
            ps.setObject(5, item.getAccountToId());
            ps.setObject(6, item.getAmount());
            if (item.getDescription() != null) {
                ps.setString(7, item.getDescription());
            }  else {
                ps.setNull(7, Types.VARCHAR);
            }

            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Произошла ошибка базы", e);
        }
    }

    @Override
    public void delete(UUID uuid) {
        String sql = """
                delete from transfer_templates where id = ?;
        """;
        try (PreparedStatement ps = ConnectionHolder.get().prepareStatement(sql)) {
            ps.setObject(1, uuid);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Произошла ошибка базы", e);
        }
    }

    @Override
    public Optional<TransferTemplate> get(UUID uuid) {
        String sql = """
                select * from transfer_templates where id = ?;
                """;
        try (PreparedStatement ps = ConnectionHolder.get().prepareStatement(sql)) {
            ps.setObject(1, uuid);
            ResultSet rs = ps.executeQuery();
            TransferTemplate result = null;
            if (rs.next()) {
                result = mapping(rs);
            }

           return Optional.ofNullable(result);
        } catch (SQLException e) {
            throw new RepositoryException("Произошла ошибка базы", e);
        }
    }

    @Override
    public void update(TransferTemplate oldItem, TransferTemplate newItem) {
        String sqlSelectTemplate = """
                select * from transfer_templates where id = ?;
                """;

        Connection connection = ConnectionHolder.get();
        try (PreparedStatement ps = connection.prepareStatement(sqlSelectTemplate)) {
            ps.setObject(1, oldItem.getId());
            ResultSet rs = ps.executeQuery();
            TransferTemplate oldTemplateToDB = null;
            if (rs.next()) {
                oldTemplateToDB = mapping(rs);
            }

            if (oldTemplateToDB == null) {
                throw new RepositoryItemExistsException("Данного шаблона нет в базе, проверьте верность данных");
            }

            if (!oldItem.equals(oldTemplateToDB)) {
                throw new SQLTransactionException("Данные уже были изменены");
            }
        } catch (SQLException e) {
            throw new RepositoryException("Произошла ошибка базы", e);
        }

        String sqlUpdateTemplate = """
                update transfer_templates set template_name = ?,
                                              amount = ?,
                                              description = ?,
                                              account_from_id = ?,
                                              account_to_id = ?
                                          where id = ?;
        """;

        try (PreparedStatement ps = connection.prepareStatement(sqlUpdateTemplate)) {
            ps.setString(1, newItem.getName());
            ps.setObject(2, newItem.getAmount());
            ps.setString(3, newItem.getDescription());
            ps.setObject(4, newItem.getAccountFromId());
            ps.setObject(5, newItem.getAccountToId());
            ps.setObject(6, oldItem.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Произошла ошибка базы", e);
        }
    }

    @Override
    public List<TransferTemplate> getAll() {
        throw new UnsupportedOperationException("Данный метод допустим только с параметром id пользователя");
    }

    @Override
    public List<TransferTemplate> getAllToPerson(UUID userId) {
        String sql = """
                select * from transfer_templates where person_id = ? order by template_name, id;
                """;

        try (PreparedStatement ps = ConnectionHolder.get().prepareStatement(sql)) {
            ps.setObject(1, userId);
            ResultSet rs = ps.executeQuery();
            List<TransferTemplate> result = new ArrayList<>();
            while (rs.next()) {
                TransferTemplate template = mapping(rs);
                result.add(template);
            }

            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Произошла ошибка базы", e);
        }
    }

    private TransferTemplate mapping(ResultSet rs) throws SQLException {
        UUID id = UUID.fromString(rs.getString("id"));
        String name = rs.getString("template_name");
        UUID personId = UUID.fromString(rs.getString("person_id"));
        UUID accountFromId = UUID.fromString(rs.getString("account_from_id"));
        UUID accountToId = UUID.fromString(rs.getString("account_to_id"));
        BigDecimal amount = rs.getBigDecimal("amount");
        String description = rs.getString("description");

        return new TransferTemplate(id, name, personId, accountFromId, accountToId, amount, description);
    }
}
