import pandas as pd
import numpy as np
from sklearn.model_selection import train_test_split
from sklearn.linear_model import LinearRegression
from sklearn.preprocessing import StandardScaler
from sklearn.metrics import mean_squared_error, r2_score
import joblib
import warnings
warnings.filterwarnings('ignore')

def load_and_prepare_data(csv_file_path, target_column, columns_to_drop):

    df = pd.read_csv(csv_file_path)
    
    # Filter for only fractals 
    df = df[df['requestType'] == "fractals"].copy()

    # Drop unwanted columns
    existing_columns_to_drop = [col for col in columns_to_drop if col in df.columns]
    df = df.drop(columns=existing_columns_to_drop)
    
    print(f"Shape after dropping columns: {df.shape}")
    print(f"Remaining columns: {df.columns.tolist()}")
    
    # Separate features (X) and target (y)
    X = df.drop(columns=[target_column])
    y = df[target_column]
    X = X.apply(pd.to_numeric, errors='coerce')
    y = pd.to_numeric(y, errors='coerce')
    
    # Handle missing values (if any)
    if X.isnull().any().any():
        print("\nHandling missing values in features...")
        X = X.fillna(X.mean())
    
    if y.isnull().any():
        print("Handling missing values in target...")
        y = y.fillna(y.mean())
    
    return X, y, df

def train_linear_regression(X, y, test_size=0.2, random_state=42, scale_features=False):

    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=test_size, random_state=random_state
    )

    scaler = None
    if scale_features:
        scaler = StandardScaler()
        X_train = scaler.fit_transform(X_train)
        X_test = scaler.transform(X_test)
    
    # Create and train the model
    model = LinearRegression()
    model.fit(X_train, y_train)
    
    # Make predictions
    y_pred_train = model.predict(X_train)
    y_pred_test = model.predict(X_test)
    
    # Evaluate the model
    train_mse = mean_squared_error(y_train, y_pred_train)
    test_mse = mean_squared_error(y_test, y_pred_test)
    train_r2 = r2_score(y_train, y_pred_train)
    test_r2 = r2_score(y_test, y_pred_test)
    
    print("\n=== Model Performance ===")
    print(f"Training MSE: {train_mse:.4f}")
    print(f"Testing MSE: {test_mse:.4f}")
    print(f"Training R² Score: {train_r2:.4f}")
    print(f"Testing R² Score: {test_r2:.4f}")
    
    print("\n=== Model Coefficients ===")
    coef_df = pd.DataFrame({
        'Feature': X.columns if not scale_features else [f'Feature_{i}' for i in range(X.shape[1])],
        'Coefficient': model.coef_
    })
    print(coef_df)
    print(f"\nIntercept: {model.intercept_:.4f}")
    
    return model, scaler, test_r2

def save_model(model, scaler, filepath='linear_regression_model.pkl'):

    # Create a dictionary with model and scaler
    model_data = {
        'model': model,
        'scaler': scaler,
        'model_type': 'LinearRegression'
    }
    
    # Save using joblib
    joblib.dump(model_data, filepath)
    print(f"\nModel saved to {filepath}")

# Function to load the model (for prediction later)
def load_model(filepath='linear_regression_model.pkl'):
    """Load a saved model"""
    model_data = joblib.load(filepath)
    return model_data['model'], model_data['scaler']

if __name__ == "__main__":

    # === CONFIGURATION ===
    CSV_FILE_PATH = '../complexity/complexities.csv'
    TARGET_COLUMN = 'weightedComplexity'
    COLUMNS_TO_DROP = ['requestType', 'size', 'F', 'K', 'seedMode', 'stopOnExtinction', 'minLength', 'seq1Length', 'seq2Length', 'stopOnFirst', 'nmethods', 'nblocks', 'ninsts']
    
    try:
        # Load and prepare data
        X, y, df = load_and_prepare_data(CSV_FILE_PATH, TARGET_COLUMN, COLUMNS_TO_DROP)
        
        # Check if we have enough data
        print(f"\nFeatures shape: {X.shape}")
        print(f"Target shape: {y.shape}")
        print(f"\nFirst few rows of features:")
        print(X.head())
        
        # Train the model (set scale_features=True if features have different scales)
        model, scaler, score = train_linear_regression(
            X, y, 
            test_size=0.2, 
            random_state=42, 
            scale_features=False
        )
        
        # Save the model
        save_model(model, scaler, 'linear_regression_model.pkl')
        
        # Optional: Make predictions on new data
        # new_data = pd.DataFrame({...})  # Your new data
        # loaded_model, loaded_scaler = load_model('linear_regression_model.pkl')
        # if loaded_scaler:
        #     new_data = loaded_scaler.transform(new_data)
        # predictions = loaded_model.predict(new_data)
        
    except FileNotFoundError:
        print(f"Error: File '{CSV_FILE_PATH}' not found. Please check the path.")
    except KeyError as e:
        print(f"Error: Column {e} not found in the CSV file.")
    except Exception as e:
        print(f"Error: {str(e)}")