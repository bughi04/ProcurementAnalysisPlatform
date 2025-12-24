# ProcurementAnalysisApp
![Java](https://img.shields.io/badge/Java-8%2B-orange?logo=java)
![Maven](https://img.shields.io/badge/Maven-3.x-C71A36?logo=apache-maven)
![Apache POI](https://img.shields.io/badge/Apache%20POI-5.2.3-D22128?logo=apache)
![JFreeChart](https://img.shields.io/badge/JFreeChart-1.5.3-blue)
![Jython](https://img.shields.io/badge/Jython-2.7.3-3776AB?logo=python)
![SLF4J](https://img.shields.io/badge/SLF4J-2.0.7-orange)

A comprehensive Java-based desktop application for analyzing public procurement data using CPV (Common Procurement Vocabulary) codes. The application provides powerful data analysis, visualization, and AI-powered insights for procurement decision-making.
> **Note**: This project was designed and implemented by me, with selective use of AI tools for research, refactoring, and productivity - similar to modern IDE assistance.

## Features

### Core Functionality
- **Excel Data Import**: Load procurement data (PAAP format) and CPV code dictionaries from Excel files
- **Advanced Search**: Query procurement items by name, CPV code, or category
- **Interactive Visualizations**: Generate charts and graphs for data analysis using JFreeChart
- **Comprehensive Reports**: Automated analysis reports with statistics, trends, and recommendations

### AI-Powered Analysis
- **AI Assistant**: Natural language querying of procurement data with intelligent responses
- **Machine Learning**: Risk classification, clustering analysis, and anomaly detection
- **Predictive Analytics**: Value prediction for future procurement items
- **Pattern Recognition**: Identify unusual spending patterns and concentration areas

### Advanced Capabilities
- **Python Scripting**: Execute custom Python scripts for specialized analysis using Jython
- **Multiple Themes**: Choose from 5 different UI themes (Light, Dark, Cyberpunk, Ocean, Forest)
- **Sound Effects**: Audio feedback for user interactions
- **Data Filtering**: Filter by value range, category, and time period

## Technologies Used

- **Java**: Core application development (Swing GUI)
- **Apache POI**: Excel file processing
- **JFreeChart**: Data visualization and charting
- **Jython**: Python scripting integration
- **SLF4J + Logback**: Logging framework
- **Maven**: Build and dependency management

## Data Files

The application requires the two Excel files in my GitHub repo:

1. **Procurement Data File** (paap-2024-site.xlsx): Contains procurement items with details such as object name, CPV codes, values (with/without VAT), financing source, and dates
2. **CPV Codes File** (lista-coduri-cpv-romana-engleza.xls): Dictionary of Common Procurement Vocabulary codes in Romanian and English

## Key Capabilities

### Analysis Features
- Total value calculations (with and without VAT)
- Category-based analysis and grouping
- Value range distribution
- Monthly and seasonal spending patterns
- Top items and categories by value
- Financing source breakdown

### Visualizations
- Pie charts for category distribution
- Bar charts for top procurement items
- Value range distributions
- Radar charts for category analysis
- Heatmaps for procurement concentration
- Time-based trend analysis

### Machine Learning
- **Risk Classification**: Automatically classify procurement items by risk level
- **Clustering**: Group similar procurement items
- **Anomaly Detection**: Identify unusual or outlier transactions
- **Value Prediction**: Estimate costs for future procurements

## Getting Started

**Prerequisites:** Java 8+, Maven 3.x
```bash
# Clone the repository
git clone https://github.com/bughi04/ProcurementAnalysisApp.git
cd ProcurementAnalysisApp

# Run the application
mvn clean javafx:run
```

The application requires two Excel files to function:
- **paap-2024-site.xlsx** (included) - Sample procurement data
- **lista-coduri-cpv-romana-engleza.xlsx** (included) - CPV codes dictionary

The application will prompt you to load these files on first launch.

## Usage Workflow

1. **Load Data**: Import your procurement Excel file and CPV codes dictionary
2. **Explore**: Use the search and filtering features to navigate your data
3. **Analyze**: Generate charts and comprehensive analysis reports
4. **Query**: Ask the AI assistant questions about your procurement data
5. **Customize**: Apply different themes and configure analysis parameters
6. **Script**: Write Python scripts for custom analysis scenarios

## Sample Analyses

The application can answer questions like:
- "What are the top 5 categories by value?"
- "Show me a summary of the procurement data"
- "Are there any unusual patterns in the data?"
- "What recommendations do you have for our procurement?"
- "Which sectors have the most contracts?"

## Technical Highlights

- **Modular Architecture**: Separation of concerns with MVC pattern
- **Extensible Design**: Easy to add new analysis features and visualizations
- **File Compatibility**: Intelligent detection of Excel file formats
- **Error Handling**: Comprehensive logging and user-friendly error messages
- **Performance**: Efficient data processing for large procurement datasets

## Development

This project demonstrates:
- Object-oriented programming principles
- GUI development with Java Swing
- Data processing and analysis
- Integration of external libraries
- Machine learning implementation
- Scripting language integration (Python via Jython)

## Future Enhancements

Potential areas for expansion:
- Database integration for larger datasets
- Web-based interface
- Export to multiple formats (PDF, CSV, JSON)
- Real-time data updates
- Collaborative features for team analysis
- Advanced ML models with deep learning
