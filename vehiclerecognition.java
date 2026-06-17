import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.File;
import java.sql.*;
import javax.imageio.ImageIO;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;

public class vehiclerecognition extends JFrame {

    static {
        System.loadLibrary("opencv_java");
    }

    private JButton uploadButton, searchButton, addButton, deleteButton, viewAllButton;
    private JTextField plateTextField, ownerTextField, apartmentTextField;
    private JLabel resultLabel, imageLabel;
    private Connection conn;

    public vehiclerecognition() {
        setTitle("Vehicle Recognition System");
        setSize(950, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        Container contentPane = getContentPane();
        contentPane.setLayout(new BorderLayout(20, 20));
        contentPane.setBackground(new Color(245, 245, 245));

        // ===== Title =====
        JLabel titleLabel = new JLabel("▣ Vehicle Recognition Application");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 28));
        titleLabel.setHorizontalAlignment(JLabel.CENTER);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(25, 0, 10, 0));
        contentPane.add(titleLabel, BorderLayout.NORTH);

        // ===== Main Panel =====
        JPanel mainPanel = new JPanel(new GridLayout(1, 2, 30, 0));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 50, 20, 50));
        mainPanel.setBackground(new Color(245, 245, 245));

        // ===== Left Image Panel =====
        JPanel imagePanel = new JPanel(new BorderLayout(10, 10));
        imagePanel.setBackground(Color.WHITE);
        imagePanel.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));

        imageLabel = new JLabel("No image selected");
        imageLabel.setPreferredSize(new Dimension(430, 300));
        imageLabel.setHorizontalAlignment(JLabel.CENTER);

        uploadButton = new JButton("+ Upload License Plate Image");
        uploadButton.setFont(new Font("Arial", Font.BOLD, 15));
        uploadButton.setPreferredSize(new Dimension(260, 45));

        JPanel uploadPanel = new JPanel();
        uploadPanel.setBackground(Color.WHITE);
        uploadPanel.add(uploadButton);

        imagePanel.add(imageLabel, BorderLayout.CENTER);
        imagePanel.add(uploadPanel, BorderLayout.SOUTH);

        // ===== Right Input Panel =====
        JPanel inputPanel = new JPanel(new GridBagLayout());
        inputPanel.setBackground(new Color(245, 245, 245));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 5, 10, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;

        plateTextField = new JTextField(20);
        ownerTextField = new JTextField(20);
        apartmentTextField = new JTextField(20);

        addInputBox(inputPanel, gbc, "▭ Plate Number", plateTextField);
        addInputBox(inputPanel, gbc, "👤 Owner Name", ownerTextField);
        addInputBox(inputPanel, gbc, "⌂ Apartment Number", apartmentTextField);

        searchButton = new JButton("Search");
        addButton = new JButton("Add Vehicle");
        viewAllButton = new JButton("View All Vehicles");

        searchButton.setFont(new Font("Arial", Font.BOLD, 15));
        addButton.setFont(new Font("Arial", Font.BOLD, 15));
        viewAllButton.setFont(new Font("Arial", Font.BOLD, 15));

        JPanel buttonRow = new JPanel(new GridLayout(1, 2, 15, 0));
        buttonRow.setBackground(new Color(245, 245, 245));
        buttonRow.add(searchButton);
        buttonRow.add(addButton);

        gbc.gridy++;
        inputPanel.add(buttonRow, gbc);

        gbc.gridy++;
        viewAllButton.setPreferredSize(new Dimension(300, 45));
        inputPanel.add(viewAllButton, gbc);

        mainPanel.add(imagePanel);
        mainPanel.add(inputPanel);

        contentPane.add(mainPanel, BorderLayout.CENTER);

    // ===== Result Label Bottom =====
        resultLabel = new JLabel("Upload an image and crop the license plate area.");
        resultLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        resultLabel.setHorizontalAlignment(JLabel.CENTER);
        resultLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 25, 0));
        contentPane.add(resultLabel, BorderLayout.SOUTH);

        connectDatabase();
        createTable();

        uploadButton.addActionListener(e -> uploadImageAndOpenCropWindow());
        searchButton.addActionListener(e -> searchVehicle());
        addButton.addActionListener(e -> addVehicle());
        viewAllButton.addActionListener(e -> showAllVehiclesWindow());

        setVisible(true);
    }

    private void addInputBox(JPanel panel, GridBagConstraints gbc, String labelText, JTextField textField) {
        JPanel box = new JPanel(new BorderLayout(10, 5));
        box.setBackground(Color.WHITE);
        box.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
        box.setPreferredSize(new Dimension(330, 75));

        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Arial", Font.BOLD, 15));
        label.setBorder(BorderFactory.createEmptyBorder(5, 10, 0, 10));

        textField.setFont(new Font("Arial", Font.PLAIN, 16));
        textField.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        box.add(label, BorderLayout.NORTH);
        box.add(textField, BorderLayout.CENTER);

        panel.add(box, gbc);
        gbc.gridy++;
    }

    private void connectDatabase() {
        try {
            conn = DriverManager.getConnection("jdbc:sqlite:vehicles.db");
            System.out.println("Database connected.");
        } catch (SQLException e) {
            resultLabel.setText("Database connection failed.");
            e.printStackTrace();
        }
    }

    private void createTable() {
        String sql = "CREATE TABLE IF NOT EXISTS vehicles ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "plate_number TEXT UNIQUE NOT NULL, "
                + "owner_name TEXT, "
                + "apartment_number TEXT"
                + ");";

        try {
            Statement stmt = conn.createStatement();
            stmt.execute(sql);
            System.out.println("Table ready.");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void uploadImageAndOpenCropWindow() {
        JFileChooser fileChooser = new JFileChooser();

        int result = fileChooser.showOpenDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();

            try {
                BufferedImage originalImage = ImageIO.read(selectedFile);

                if (originalImage == null) {
                    resultLabel.setText("Invalid image file.");
                    return;
                }

                openCropWindow(originalImage);

            } catch (Exception e) {
                resultLabel.setText("Failed to load image.");
                e.printStackTrace();
            }
        }
    }

    private void openCropWindow(BufferedImage originalImage) {
        JFrame cropFrame = new JFrame("Crop License Plate Area");
        cropFrame.setSize(900, 700);
        cropFrame.setLocationRelativeTo(this);

        CropPanel cropPanel = new CropPanel(originalImage);

        JButton rotateLeftButton = new JButton("Rotate Left");
        JButton rotateRightButton = new JButton("Rotate Right");
        JButton useButton = new JButton("Use Selected Area");

        JLabel guideLabel = new JLabel(
                "Rotate if needed, drag over the license plate area, then click Use Selected Area."
        );

        rotateLeftButton.addActionListener(e -> cropPanel.rotateLeft());
        rotateRightButton.addActionListener(e -> cropPanel.rotateRight());

        useButton.addActionListener(e -> {
            BufferedImage croppedImage = cropPanel.getCroppedImage();

            if (croppedImage == null) {
                JOptionPane.showMessageDialog(cropFrame, "Please drag to select an area first.");
                return;
            }

            cropFrame.dispose();

            showCroppedImageOnMain(croppedImage);
            runOCR(croppedImage);
        });

        JPanel bottomPanel = new JPanel();
        bottomPanel.add(guideLabel);
        bottomPanel.add(rotateLeftButton);
        bottomPanel.add(rotateRightButton);
        bottomPanel.add(useButton);

        cropFrame.setLayout(new BorderLayout());
        cropFrame.add(new JScrollPane(cropPanel), BorderLayout.CENTER);
        cropFrame.add(bottomPanel, BorderLayout.SOUTH);
        cropFrame.setVisible(true);
    }

    private void showCroppedImageOnMain(BufferedImage image) {
        Image resizedImage = image.getScaledInstance(500, 220, Image.SCALE_SMOOTH);
        imageLabel.setText("");
        imageLabel.setIcon(new ImageIcon(resizedImage));
    }

    private void runOCR(BufferedImage image) {
        try {
            BufferedImage processedImage = preprocessForOCR(image);
            showCroppedImageOnMain(processedImage);

            Tesseract tesseract = new Tesseract();
            tesseract.setDatapath("tessdata");
            tesseract.setLanguage("kor");
            tesseract.setPageSegMode(8);

            String ocrResult = tesseract.doOCR(processedImage);
            System.out.println("OCR original result: " + ocrResult);

            String cleanedText = ocrResult.replaceAll("[^0-9가-힣]", "");
            cleanedText = correctKoreanPlate(cleanedText);

            System.out.println("Corrected result: " + cleanedText);

            plateTextField.setText(cleanedText);
            resultLabel.setText("OCR completed. Please check or edit the plate number.");

        } catch (TesseractException e) {
            resultLabel.setText("OCR failed. Please enter plate number manually.");
            e.printStackTrace();
        }
    }

    private BufferedImage preprocessForOCR(BufferedImage inputImage) {
    Mat mat = bufferedImageToMat(inputImage);

    Mat gray = new Mat();
    Imgproc.cvtColor(mat, gray, Imgproc.COLOR_BGR2GRAY);

    Mat resized = new Mat();
    Imgproc.resize(
        gray,
        resized,
        new Size(gray.width() * 2, gray.height() * 2)
    );

    return matToBufferedImage(resized);
}

    private Mat bufferedImageToMat(BufferedImage image) {
        BufferedImage converted = new BufferedImage(
                image.getWidth(),
                image.getHeight(),
                BufferedImage.TYPE_3BYTE_BGR
        );

        Graphics2D g = converted.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();

        byte[] data = ((DataBufferByte) converted.getRaster().getDataBuffer()).getData();

        Mat mat = new Mat(converted.getHeight(), converted.getWidth(), CvType.CV_8UC3);
        mat.put(0, 0, data);

        return mat;
    }

    private BufferedImage matToBufferedImage(Mat mat) {
        int type = BufferedImage.TYPE_BYTE_GRAY;

        if (mat.channels() > 1) {
            type = BufferedImage.TYPE_3BYTE_BGR;
        }

        int bufferSize = mat.channels() * mat.cols() * mat.rows();
        byte[] buffer = new byte[bufferSize];

        mat.get(0, 0, buffer);

        BufferedImage image = new BufferedImage(mat.cols(), mat.rows(), type);
        byte[] targetPixels = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();

        System.arraycopy(buffer, 0, targetPixels, 0, buffer.length);

        return image;
    }

    private String correctKoreanPlate(String text) {
        text = text.trim();

        String[] koreanPlateChars = {
                "가", "나", "다", "라", "마",
                "거", "너", "더", "러", "머",
                "버", "서", "어", "저",
                "고", "노", "도", "로", "모",
                "보", "소", "오", "조",
                "구", "누", "두", "루", "무",
                "부", "수", "우", "주",
                "허", "하", "호"
        };

        if (text.matches("\\d{2,3}[가-힣]\\d{4}")) {
            return text;
        }

        String onlyNumbers = text.replaceAll("[^0-9]", "");

        if (onlyNumbers.length() < 6) {
            return text;
        }

        String back = onlyNumbers.substring(onlyNumbers.length() - 4);
        String front = onlyNumbers.substring(0, onlyNumbers.length() - 4);

        if (front.length() > 3) {
            front = front.substring(0, 3);
        }

        if (front.length() < 2) {
            return text;
        }

        for (String ch : koreanPlateChars) {
            if (text.contains(ch)) {
                return front + ch + back;
            }
        }

        return front + "가" + back;
    }

    private void addVehicle() {
        String plate = plateTextField.getText().trim();
        String owner = ownerTextField.getText().trim();
        String apartment = apartmentTextField.getText().trim();

        if (plate.isEmpty()) {
            resultLabel.setText("Please enter a plate number.");
            return;
        }

        String sql = "INSERT INTO vehicles (plate_number, owner_name, apartment_number) VALUES (?, ?, ?)";

        try {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, plate);
            pstmt.setString(2, owner);
            pstmt.setString(3, apartment);
            pstmt.executeUpdate();

            resultLabel.setText("Vehicle added successfully.");

        } catch (SQLException e) {
            resultLabel.setText("This vehicle may already be registered.");
        }
    }

    private void searchVehicle() {
        String plate = plateTextField.getText().trim();

        if (plate.isEmpty()) {
            resultLabel.setText("Please enter a plate number.");
            return;
        }

        String sql = "SELECT * FROM vehicles WHERE plate_number = ?";

        try {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, plate);

            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String owner = rs.getString("owner_name");
                String apartment = rs.getString("apartment_number");

                resultLabel.setText("Registered Vehicle | Owner: " + owner + " | Apt: " + apartment);
            } else {
                resultLabel.setText("Unregistered Vehicle");
            }

        } catch (SQLException e) {
            resultLabel.setText("Search failed.");
            e.printStackTrace();
        }
    }

    private void deleteVehicle() {
        String plate = plateTextField.getText().trim();

        if (plate.isEmpty()) {
            resultLabel.setText("Please enter a plate number.");
            return;
        }

        deleteVehicleByPlate(plate);
    }

    private void deleteVehicleByPlate(String plate) {
        String sql = "DELETE FROM vehicles WHERE plate_number = ?";

        try {
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, plate);

            int rows = pstmt.executeUpdate();

            if (rows > 0) {
                resultLabel.setText("Vehicle deleted successfully.");
            } else {
                resultLabel.setText("Vehicle not found.");
            }

        } catch (SQLException e) {
            resultLabel.setText("Delete failed.");
            e.printStackTrace();
        }
    }

    private void showAllVehiclesWindow() {
        JFrame listFrame = new JFrame("Registered Vehicle List");
        listFrame.setSize(700, 400);
        listFrame.setLocationRelativeTo(this);

        String[] columnNames = {"ID", "Plate Number", "Owner", "Apartment", "Delete"};

        DefaultTableModel model = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 4;
            }
        };

        JTable table = new JTable(model);
        table.setRowHeight(30);

        loadVehicleData(model);

        table.getColumn("Delete").setCellRenderer(new ButtonRenderer());
        table.getColumn("Delete").setCellEditor(new ButtonEditor(new JCheckBox(), table, model));

        JScrollPane scrollPane = new JScrollPane(table);

        listFrame.add(scrollPane);
        listFrame.setVisible(true);
    }

    private void loadVehicleData(DefaultTableModel model) {
        model.setRowCount(0);

        String sql = "SELECT * FROM vehicles";

        try {
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql);

            while (rs.next()) {
                Object[] row = {
                        rs.getInt("id"),
                        rs.getString("plate_number"),
                        rs.getString("owner_name"),
                        rs.getString("apartment_number"),
                        "Delete"
                };

                model.addRow(row);
            }

        } catch (SQLException e) {
            resultLabel.setText("Failed to load vehicle list.");
            e.printStackTrace();
        }
    }

    class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() {
            setText("Delete");
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            return this;
        }
    }

    class ButtonEditor extends DefaultCellEditor {
        private JButton button;
        private JTable table;
        private DefaultTableModel model;

        public ButtonEditor(JCheckBox checkBox, JTable table, DefaultTableModel model) {
            super(checkBox);

            this.table = table;
            this.model = model;
            button = new JButton("Delete");

            button.addActionListener(e -> {
                int row = table.getSelectedRow();

                if (row >= 0) {
                    String plate = table.getValueAt(row, 1).toString();

                    int confirm = JOptionPane.showConfirmDialog(
                            null,
                            "Delete vehicle: " + plate + "?",
                            "Confirm Delete",
                            JOptionPane.YES_NO_OPTION
                    );

                    if (confirm == JOptionPane.YES_OPTION) {
                        deleteVehicleByPlate(plate);
                        loadVehicleData(model);
                    }
                }

                fireEditingStopped();
            });
        }

        @Override
        public Component getTableCellEditorComponent(
                JTable table, Object value, boolean isSelected,
                int row, int column) {
            return button;
        }
    }

    class CropPanel extends JPanel {
        private BufferedImage originalImage;
        private BufferedImage displayImage;
        private double scale;

        private int startX, startY, endX, endY;
        private Rectangle selection;

        public CropPanel(BufferedImage originalImage) {
            this.originalImage = originalImage;
            updateDisplayImage();
            setupMouseEvents();
        }

        private void updateDisplayImage() {
            int maxWidth = 850;
            int maxHeight = 600;

            double scaleX = (double) maxWidth / originalImage.getWidth();
            double scaleY = (double) maxHeight / originalImage.getHeight();
            scale = Math.min(scaleX, scaleY);

            int displayWidth = (int) (originalImage.getWidth() * scale);
            int displayHeight = (int) (originalImage.getHeight() * scale);

            Image tempImage = originalImage.getScaledInstance(
                    displayWidth, displayHeight, Image.SCALE_SMOOTH
            );

            displayImage = new BufferedImage(displayWidth, displayHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = displayImage.createGraphics();
            g2.drawImage(tempImage, 0, 0, null);
            g2.dispose();

            setPreferredSize(new Dimension(displayWidth, displayHeight));
            revalidate();
            repaint();
        }

        private void setupMouseEvents() {
            MouseAdapter mouseAdapter = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    startX = e.getX();
                    startY = e.getY();
                    endX = startX;
                    endY = startY;
                    selection = new Rectangle();
                    repaint();
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    endX = e.getX();
                    endY = e.getY();
                    updateSelection();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    endX = e.getX();
                    endY = e.getY();
                    updateSelection();
                }
            };

            addMouseListener(mouseAdapter);
            addMouseMotionListener(mouseAdapter);
        }

        private void updateSelection() {
            int x = Math.min(startX, endX);
            int y = Math.min(startY, endY);
            int width = Math.abs(startX - endX);
            int height = Math.abs(startY - endY);

            selection = new Rectangle(x, y, width, height);
            repaint();
        }

        public void rotateRight() {
            originalImage = rotateImage(originalImage, 90);
            selection = null;
            updateDisplayImage();
        }

        public void rotateLeft() {
            originalImage = rotateImage(originalImage, -90);
            selection = null;
            updateDisplayImage();
        }

        private BufferedImage rotateImage(BufferedImage image, int degrees) {
            int width = image.getWidth();
            int height = image.getHeight();

            BufferedImage rotatedImage = new BufferedImage(height, width, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = rotatedImage.createGraphics();

            if (degrees == 90) {
                g2.translate(height, 0);
                g2.rotate(Math.toRadians(90));
            } else if (degrees == -90) {
                g2.translate(0, width);
                g2.rotate(Math.toRadians(-90));
            }

            g2.drawImage(image, 0, 0, null);
            g2.dispose();

            return rotatedImage;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            g.drawImage(displayImage, 0, 0, null);

            if (selection != null) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setColor(Color.RED);
                g2.setStroke(new BasicStroke(2));
                g2.draw(selection);
            }
        }

        public BufferedImage getCroppedImage() {
            if (selection == null || selection.width <= 0 || selection.height <= 0) {
                return null;
            }

            int realX = (int) (selection.x / scale);
            int realY = (int) (selection.y / scale);
            int realWidth = (int) (selection.width / scale);
            int realHeight = (int) (selection.height / scale);

            realX = Math.max(0, realX);
            realY = Math.max(0, realY);

            if (realX + realWidth > originalImage.getWidth()) {
                realWidth = originalImage.getWidth() - realX;
            }

            if (realY + realHeight > originalImage.getHeight()) {
                realHeight = originalImage.getHeight() - realY;
            }

            return originalImage.getSubimage(realX, realY, realWidth, realHeight);
        }
    }

    public static void main(String[] args) {
        new vehiclerecognition();
    }
}