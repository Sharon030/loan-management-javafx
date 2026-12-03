package controller;
import javafx.stage.FileChooser;
import javafx.beans.property.ReadOnlyStringWrapper;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Comparator;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import model.Loan;
import model.Model;
import model.User;

public class ManageLoansController {

    private final Model model;
    private final Stage stage;
    private TableView<Loan> loanTable;

    public ManageLoansController(Stage parentStage, Model model) {
        this.model = model;
        this.stage = new Stage();
    }

    public void showStage() {

        loanTable = new TableView<>();

        TableColumn<Loan, Integer> idColumn = new TableColumn<>("Loan ID");
        idColumn.setCellValueFactory(new PropertyValueFactory<>("loanId"));

        TableColumn<Loan, String> codeColumn = new TableColumn<>("Item Code");
        codeColumn.setCellValueFactory( new PropertyValueFactory<>("itemCode"));

        TableColumn<Loan, String> nameColumn = new TableColumn<>("Item Name");
        nameColumn.setCellValueFactory( new PropertyValueFactory<>("itemName"));

        TableColumn<Loan, String> borrowerColumn = new TableColumn<>("Borrower");
        borrowerColumn.setCellValueFactory( new PropertyValueFactory<>("borrowerName"));

        TableColumn<Loan, String> categoryColumn = new TableColumn<>("Category");
        categoryColumn.setCellValueFactory( new PropertyValueFactory<>("category"));

        TableColumn<Loan, String> loanDateColumn = new TableColumn<>("Loan Date");
        loanDateColumn.setCellValueFactory( new PropertyValueFactory<>("loanDate"));

        TableColumn<Loan, String> dueDateColumn = new TableColumn<>("Due Date");
        dueDateColumn.setCellValueFactory( new PropertyValueFactory<>("dueDate"));

        TableColumn<Loan, String> returnDateColumn = new TableColumn<>("Return Date");
        returnDateColumn.setCellValueFactory( new PropertyValueFactory<>("returnDate"));

        TableColumn<Loan, String> statusColumn = new TableColumn<>("Status");
        statusColumn.setCellValueFactory(cellData -> new ReadOnlyStringWrapper(getLoanStatus(cellData.getValue())));

        TableColumn<Loan, String> noteColumn = new TableColumn<>("Note");
        noteColumn.setCellValueFactory(cellData -> {
            String note = cellData.getValue().getNote();
            return new ReadOnlyStringWrapper( note == null || note.isBlank() ? "-" : note);
        });

        loanTable.getColumns().addAll( idColumn, codeColumn, nameColumn, borrowerColumn, categoryColumn,
                loanDateColumn, dueDateColumn, returnDateColumn, statusColumn, noteColumn);

        loanTable.setPlaceholder( new Label("You haven't recorded any loans yet."));

        loanTable.setColumnResizePolicy( TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        Button addButton = new Button("Add Loan");
        Button editButton = new Button("Edit Loan");
        Button returnedButton = new Button("Mark Returned");
        Button deleteButton = new Button("Delete Loan");
        Button refreshButton = new Button("Refresh");
        Button exportButton = new Button("Export to Text File");
        Button closeButton = new Button("Close");

        addButton.setOnAction(event -> handleAddLoan());
        editButton.setOnAction(event -> handleEditLoan());
        returnedButton.setOnAction(event -> handleMarkReturned());
        deleteButton.setOnAction(event -> handleDeleteLoan());
        refreshButton.setOnAction(event -> loadLoans());
        exportButton.setOnAction(event -> handleExportLoans());
        closeButton.setOnAction(event -> closeStage());

        HBox buttons = new HBox( 10, addButton, editButton, returnedButton, deleteButton, refreshButton, exportButton, closeButton);
        buttons.setPadding(new Insets(10));
        BorderPane root = new BorderPane();
        Label heading = new Label("Manage My Loans");
        heading.setPadding(new Insets(10));

        root.setTop(heading);
        root.setCenter(loanTable);
        root.setBottom(buttons);

        loadLoans();

        Scene scene = new Scene(root, 1100, 500);
        stage.setTitle("LoanDesk - Manage Loans");
        stage.setScene(scene);
        stage.setMinWidth(850);
        stage.setMinHeight(400);
        stage.show();
    }

    /*
     * Allows HomeController to close this window during logout.
     */
    public void closeStage() {
        stage.close();
    }

    // LOAD LOANS

    private void loadLoans() {

        User currentUser = model.getCurrentUser();

        if (currentUser == null) {
            showMessage( Alert.AlertType.ERROR, "Login Required", "No user is currently logged in.");
            return;
        }

        try {
            List<Loan> loans = model.getLoanDao().getLoans( currentUser.getUsername());

            // Assignment requirement: newest loan date first, then highest ID.
            loans.sort(Comparator .comparing(Loan::getLoanDate,
                            Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(Loan::getLoanId, Comparator.reverseOrder()));

            loanTable.setItems( FXCollections.observableArrayList(loans));

        } 
        
        catch (SQLException e) {
            e.printStackTrace();

            showMessage( Alert.AlertType.ERROR, "Database Error", "Could not load loans: " + e.getMessage());
        }
    }

    // ADD LOAN

    private void handleAddLoan() {

        User currentUser = model.getCurrentUser();

        if (currentUser == null) {
            showMessage(Alert.AlertType.ERROR, "Login Required", "Please log in before adding a loan.");
            return;
        }

        TextField itemCodeField = new TextField();
        TextField itemNameField = new TextField();
        TextField borrowerField = new TextField();

        ComboBox<String> categoryBox = new ComboBox<>();
        categoryBox.setItems(FXCollections.observableArrayList( "Tools", "Electronics", "Outdoor", "Other"));
        categoryBox.setPromptText("Select category");

        DatePicker dueDatePicker = new DatePicker(LocalDate.now());

        TextArea noteArea = new TextArea();
        noteArea.setPrefRowCount(3);
        noteArea.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));

        grid.add(new Label("Item code:"), 0, 0);
        grid.add(itemCodeField, 1, 0);

        grid.add(new Label("Item name:"), 0, 1);
        grid.add(itemNameField, 1, 1);

        grid.add(new Label("Borrower name:"), 0, 2);
        grid.add(borrowerField, 1, 2);

        grid.add(new Label("Category:"), 0, 3);
        grid.add(categoryBox, 1, 3);

        grid.add(new Label("Due date:"), 0, 4);
        grid.add(dueDatePicker, 1, 4);

        grid.add(new Label("Note (optional):"), 0, 5);
        grid.add(noteArea, 1, 5);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add Loan");
        dialog.setHeaderText("Enter the loan details.");

        dialog.getDialogPane().getButtonTypes().addAll( ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(grid);

        dialog.showAndWait().ifPresent(button -> {

            if (button != ButtonType.OK) {
                return;
            }

            String itemCode = itemCodeField.getText().trim().toUpperCase();
            String itemName = itemNameField.getText().trim();
            String borrower = borrowerField.getText().trim();
            String category = categoryBox.getValue();
            LocalDate dueDate = dueDatePicker.getValue();
            String note = noteArea.getText().trim();

            if (itemCode.isEmpty() || itemName.isEmpty() || borrower.isEmpty() || category == null || dueDate == null) {

                showMessage(
                        Alert.AlertType.WARNING, "Missing Information", "Please complete all required fields.");
                return;
            }

            if (!itemCode.matches("[A-Z0-9-]{1,20}")) {
                showMessage(
                        Alert.AlertType.WARNING, "Invalid Item Code", "Use 1–20 English letters, digits, or hyphens.");
                return;
            }

            if (itemName.length() > 80 || borrower.length() > 60 || note.length() > 250) {

                showMessage(
                        Alert.AlertType.WARNING,
                        "Input Too Long", "Item name: maximum 80 characters.\n"
                        + "Borrower name: maximum 60 characters.\n" + "Note: maximum 250 characters.");
                return;
            }

            if (dueDate.isBefore(LocalDate.now())) {
                showMessage( Alert.AlertType.WARNING, "Invalid Due Date", "The due date cannot be before today.");
                return;
            }

            Loan loan = new Loan();

            loan.setItemCode(itemCode);
            loan.setItemName(itemName);
            loan.setBorrowerName(borrower);
            loan.setCategory(category);
            loan.setLoanDate(LocalDate.now().toString());
            loan.setDueDate(dueDate.toString());
            loan.setReturnDate(null);
            loan.setNote(note);
            loan.setUserId(currentUser.getUserId());

            try {
                boolean added = model.getLoanDao().addLoan(loan);

                if (added) {
                    showMessage( Alert.AlertType.INFORMATION,
                            "Loan Added", "The loan was added successfully.");
                    loadLoans();
                } 
                
                else {
                    showMessage( Alert.AlertType.WARNING,
                            "Duplicate Item Code", "This item already has an active loan. " + "Return or delete the existing loan first.");
                }

            } 
            
            catch (SQLException e) {
                e.printStackTrace();

                showMessage( Alert.AlertType.ERROR, "Database Error", "Could not add the loan: " + e.getMessage());
            }
        });
    }
    
    // EDIT LOAN

    private void handleEditLoan() {

        Loan selectedLoan = loanTable.getSelectionModel().getSelectedItem();

        if (selectedLoan == null) {
            showMessage(
                    Alert.AlertType.WARNING, "No Loan Selected", "Please select a loan first.");
            return;
        }

        if (isReturned(selectedLoan)) {
            showMessage(
                    Alert.AlertType.WARNING, "Loan Already Returned", "Returned loans cannot be edited.");
            return;
        }

        TextField itemCodeField = new TextField(selectedLoan.getItemCode());

        TextField itemNameField = new TextField(selectedLoan.getItemName());

        TextField borrowerField = new TextField(selectedLoan.getBorrowerName());

        ComboBox<String> categoryBox = new ComboBox<>();
        categoryBox.setItems(FXCollections.observableArrayList( "Tools", "Electronics", "Outdoor", "Other"));
        categoryBox.setValue(selectedLoan.getCategory());

        DatePicker dueDatePicker = new DatePicker(LocalDate.parse(selectedLoan.getDueDate()));

        TextArea noteArea = new TextArea(selectedLoan.getNote() == null ? "" : selectedLoan.getNote());
        noteArea.setPrefRowCount(3);
        noteArea.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));

        grid.add(new Label("Item code:"), 0, 0);
        grid.add(itemCodeField, 1, 0);

        grid.add(new Label("Item name:"), 0, 1);
        grid.add(itemNameField, 1, 1);

        grid.add(new Label("Borrower name:"), 0, 2);
        grid.add(borrowerField, 1, 2);

        grid.add(new Label("Category:"), 0, 3);
        grid.add(categoryBox, 1, 3);

        grid.add(new Label("Due date:"), 0, 4);
        grid.add(dueDatePicker, 1, 4);

        grid.add(new Label("Note (optional):"), 0, 5);
        grid.add(noteArea, 1, 5);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Loan");
        dialog.setHeaderText("Update the selected loan.");

        dialog.getDialogPane().getButtonTypes().addAll( ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(grid);

        dialog.showAndWait().ifPresent(button -> {

            if (button != ButtonType.OK) {
                return;
            }

            String itemCode = itemCodeField.getText() .trim().toUpperCase();
            String itemName = itemNameField.getText().trim();
            String borrower = borrowerField.getText().trim();
            String category = categoryBox.getValue();
            LocalDate dueDate = dueDatePicker.getValue();
            String note = noteArea.getText().trim();

            if (itemCode.isEmpty() || itemName.isEmpty() || borrower.isEmpty() || category == null || dueDate == null) {

                showMessage(
                        Alert.AlertType.WARNING, "Missing Information", "Please complete all required fields.");
                return;
            }

            if (!itemCode.matches("[A-Z0-9-]{1,20}")) {
                showMessage(
                        Alert.AlertType.WARNING, "Invalid Item Code", "Use 1–20 English letters, digits, or hyphens.");
                return;
            }

            if (itemName.length() > 80 || borrower.length() > 60 || note.length() > 250) {

                showMessage(
                        Alert.AlertType.WARNING, "Input Too Long",
                        "Item name: maximum 80 characters.\n" + "Borrower name: maximum 60 characters.\n" + "Note: maximum 250 characters.");
                return;
            }

            if (dueDate.isBefore(LocalDate.now())) {
                showMessage( Alert.AlertType.WARNING, "Invalid Due Date", "The due date cannot be before today.");
                return;
            }

            User currentUser = model.getCurrentUser();

            if (currentUser == null) {
                showMessage( Alert.AlertType.ERROR, "Login Required", "No user is currently logged in.");
                return;
            }

            // Update the selected loan's editable fields.
            selectedLoan.setItemCode(itemCode);
            selectedLoan.setItemName(itemName);
            selectedLoan.setBorrowerName(borrower);
            selectedLoan.setCategory(category);
            selectedLoan.setDueDate(dueDate.toString());
            selectedLoan.setNote(note);

            try {
                boolean updated = model.getLoanDao().updateLoan( selectedLoan, currentUser.getUsername());

                if (updated) {
                    showMessage( Alert.AlertType.INFORMATION, "Loan Updated", "The loan was updated successfully.");
                    loadLoans();
                } 
                
                else {
                    showMessage(
                            Alert.AlertType.WARNING, "Update Failed", "The loan could not be updated. "
                            + "Check whether another active loan " + "already uses this item code.");
                }

            } 
            
            catch (SQLException e) {
                e.printStackTrace();

                showMessage(
                        Alert.AlertType.ERROR, "Database Error", "Could not update the loan: " + e.getMessage());
            }
        });
    }

    // MARK RETURNED

    private void handleMarkReturned() {

        Loan selectedLoan = loanTable.getSelectionModel().getSelectedItem();

        if (selectedLoan == null) {
            showMessage( Alert.AlertType.WARNING, "No Loan Selected", "Please select a loan first.");
            return;
        }

        if (isReturned(selectedLoan)) {
            showMessage(
                    Alert.AlertType.INFORMATION, "Already Returned", "This loan has already been returned.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Confirm Return");
        confirmation.setHeaderText( "Mark this item as returned?");
        confirmation.setContentText( "Item: " + selectedLoan.getItemName()
                + "\nItem code: " + selectedLoan.getItemCode() + "\nReturn date: " + LocalDate.now());

        confirmation.showAndWait().ifPresent(response -> {

            if (response != ButtonType.OK) {
                return;
            }

            User currentUser = model.getCurrentUser();

            if (currentUser == null) {
                showMessage( Alert.AlertType.ERROR, "Login Required", "No user is currently logged in.");
                return;
            }

            try {
                boolean returned = model.getLoanDao().returnLoan( selectedLoan.getLoanId(), currentUser.getUsername(), LocalDate.now().toString());

                if (returned) {
                    showMessage(
                            Alert.AlertType.INFORMATION, "Item Returned", "The item has been marked as returned.");
                    loadLoans();
                } else {
                    showMessage( Alert.AlertType.WARNING,
                            "Return Failed", "The loan could not be returned. " + "It may already have been returned.");
                }

            } catch (SQLException e) {
                e.printStackTrace();

                showMessage( Alert.AlertType.ERROR, "Database Error", "Could not mark the loan as returned: "
                        + e.getMessage());
            }
        });
    }

    // DELETE LOAN

    private void handleDeleteLoan() {

        Loan selectedLoan = loanTable.getSelectionModel().getSelectedItem();

        if (selectedLoan == null) {
            showMessage( Alert.AlertType.WARNING, "No Loan Selected", "Please select a loan to delete.");
            return;
        }

        if (isReturned(selectedLoan)) {
            showMessage( Alert.AlertType.WARNING,
                    "Returned Loan", "Returned loans must remain in the loan history " + "and cannot be deleted.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Delete Loan");
        confirmation.setHeaderText( "Are you sure you want to delete this loan?");
        confirmation.setContentText( "Item: " + selectedLoan.getItemName()
                + "\nItem code: " + selectedLoan.getItemCode() + "\n\nThis action cannot be undone.");

        confirmation.showAndWait().ifPresent(response -> {

            if (response != ButtonType.OK) {
                return;
            }

            User currentUser = model.getCurrentUser();

            if (currentUser == null) {
                showMessage( Alert.AlertType.ERROR, "Login Required", "No user is currently logged in.");
                return;
            }

            try {
                boolean deleted = model.getLoanDao().deleteLoan( selectedLoan.getLoanId(), currentUser.getUsername());

                if (deleted) {
                    showMessage( Alert.AlertType.INFORMATION, "Loan Deleted", "The loan was deleted successfully.");
                    loadLoans();
                } else {
                    showMessage( Alert.AlertType.WARNING, "Delete Failed", "The loan could not be deleted. " + "It may already have been returned.");
                }

            } catch (SQLException e) {
                e.printStackTrace();

                showMessage( Alert.AlertType.ERROR, "Database Error", "Could not delete the loan: " + e.getMessage());
            }
        });
    }

    // EXPORT LOANS TO A TEXT FILE

    private void handleExportLoans() {
        User currentUser = model.getCurrentUser();

        if (currentUser == null) {
            showMessage(
                    Alert.AlertType.ERROR, "Login Required", "Please log in before exporting loans.");
            return;
        }

        try {
            // Reload from the database immediately before export so the
            // export contains the latest records for this signed-in user.
            List<Loan> loans = model.getLoanDao().getLoans(currentUser.getUsername());

            // Keep export order consistent with the loan-management table.
            loans.sort(Comparator.comparing(Loan::getLoanDate,
                            Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(Loan::getLoanId, Comparator.reverseOrder()));

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Export Loans");
            fileChooser.setInitialFileName( "LoanDesk_Loans_" + safeFileName(currentUser.getUsername()) + ".txt");
            fileChooser.getExtensionFilters().add( new FileChooser.ExtensionFilter("Text files (*.txt)", "*.txt"));

            Stage owner = stage;
            java.io.File selectedFile = fileChooser.showSaveDialog(owner);

            if (selectedFile == null) {
                return; // The user cancelled the save dialog.
            }

            Path path = selectedFile.toPath();

            // Explicitly ask before replacing an existing file.
            if (Files.exists(path)) {
                Alert overwriteAlert = new Alert(Alert.AlertType.CONFIRMATION);
                overwriteAlert.setTitle("Confirm Overwrite");
                overwriteAlert.setHeaderText("The selected file already exists.");
                overwriteAlert.setContentText( "Do you want to replace " + path.getFileName() + "?");
                overwriteAlert.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);

                if (overwriteAlert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                    return;
                }
            }

            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {

                writer.write("LoanDesk - Loan Register");
                writer.newLine();
                writer.write("User: " + cleanForText(currentUser.getFirstName()) + " " + cleanForText(currentUser.getLastName())
                        + " (" + cleanForText(currentUser.getUsername()) + ")");
                writer.newLine();
                writer.write("Exported: " + LocalDateTime.now().format( DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                writer.newLine();
                writer.newLine();

                writer.write("Loan ID\tItem Code\tItem Name\tBorrower Name\tCategory" + "\tLoan Date\tDue Date\tReturn Date\tStatus\tNote");
                writer.newLine();

                if (loans.isEmpty()) {
                    writer.write("No loans found.");
                    writer.newLine();
                } 
                
                else {
                    for (Loan loan : loans) {
                        writer.write(String.valueOf(loan.getLoanId()));
                        writer.write("\t" + cleanForText(loan.getItemCode()));
                        writer.write("\t" + cleanForText(loan.getItemName()));
                        writer.write("\t" + cleanForText(loan.getBorrowerName()));
                        writer.write("\t" + cleanForText(loan.getCategory()));
                        writer.write("\t" + cleanForText(loan.getLoanDate()));
                        writer.write("\t" + cleanForText(loan.getDueDate()));
                        writer.write("\t" + cleanForText(loan.getReturnDate()));
                        writer.write("\t" + getLoanStatus(loan));
                        writer.write("\t" + cleanForText(loan.getNote()));
                        writer.newLine();
                    }
                }
            }

            showMessage( Alert.AlertType.INFORMATION, "Export Successful", "Your loan register was exported to:\n" + path.toAbsolutePath());

        } 
        
        catch (SQLException | IOException e) {
            e.printStackTrace();
            showMessage( Alert.AlertType.ERROR, "Export Failed", "Could not export the loan register: " + e.getMessage());
        }
    }

    private String getLoanStatus(Loan loan) {
        if (isReturned(loan)) {
            return "Returned";
        }

        try {
            if (loan.getDueDate() != null && !loan.getDueDate().isBlank()
                    && LocalDate.parse(loan.getDueDate()).isBefore(LocalDate.now())) {
                return "Overdue";
            }
        } catch (RuntimeException e) {
            // If an old or malformed date is encountered it avoids crashing
        }

        return "On Loan";
    }

    private String cleanForText(String value) {
        if (value == null) {
            return "";
        }

        // Keep the tab-separated export on one line for one loan.
        return value.replace('\t', ' ').replace('\r', ' ').replace('\n', ' ');
    }

    private String safeFileName(String value) {
        if (value == null || value.isBlank()) {
            return "user";
        }
        return value.replaceAll("[^A-Za-z0-9_-]", "_");
    }
    
    // HELPER METHODS

    private boolean isReturned(Loan loan) {
        return loan.getReturnDate() != null && !loan.getReturnDate().isBlank();
    }

    private void showMessage( Alert.AlertType type, String title, String message) {

        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
