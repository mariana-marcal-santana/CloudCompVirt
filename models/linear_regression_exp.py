import pandas as pd
import numpy as np
from sklearn.model_selection import train_test_split
from sklearn.linear_model import LinearRegression
from sklearn.preprocessing import StandardScaler, PolynomialFeatures
from sklearn.metrics import mean_squared_error, r2_score, mean_absolute_error
import joblib
import warnings
warnings.filterwarnings('ignore')

# TODO: clean comments

def engineer_features(X, add_polynomial=False, degree=2, add_log=False):
    """
    Add interaction features to better capture the multiplicative nature.
    Returns engineered features and the feature names.
    """
    X_eng = X.copy()
    
    # Basic multiplicative features
    X_eng['width_height'] = X_eng['width'] * X_eng['height']
    X_eng['width_iter'] = X_eng['width'] * X_eng['maxIterations']
    X_eng['height_iter'] = X_eng['height'] * X_eng['maxIterations']
    X_eng['product'] = X_eng['width'] * X_eng['height'] * X_eng['maxIterations']
    
    # Optionally add polynomial features (quadratic, cubic, etc.) – may be overkill
    if add_polynomial:
        poly = PolynomialFeatures(degree=degree, include_bias=False, interaction_only=False)
        # Keep only the engineered features plus original ones?
        # For simplicity, we apply polynomial only to original features
        original_cols = ['width', 'height', 'maxIterations']
        X_poly = poly.fit_transform(X[original_cols])
        poly_feature_names = poly.get_feature_names_out(original_cols)
        for i, name in enumerate(poly_feature_names):
            X_eng[name] = X_poly[:, i]
    
    return X_eng

def load_and_prepare_data(csv_file_path, target_column, columns_to_drop, log_target=False):
    """
    Load CSV, filter for fractals, drop unwanted columns, and return X, y.
    Optionally apply log transformation to target.
    """
    df = pd.read_csv(csv_file_path)
    df = df[df['requestType'] == "fractals"].copy()
    
    # Drop specified columns
    existing_drop = [col for col in columns_to_drop if col in df.columns]
    df = df.drop(columns=existing_drop)
    
    print(f"Shape after dropping columns: {df.shape}")
    print(f"Remaining columns: {df.columns.tolist()}")
    
    # Separate features and target
    X = df.drop(columns=[target_column])
    y = df[target_column].copy()
    X = X.apply(pd.to_numeric, errors='coerce')
    y = pd.to_numeric(y, errors='coerce')
    
    # Handle missing values (if any)
    if X.isnull().any().any():
        print("Handling missing values in features...")
        X = X.fillna(X.mean())

    if y.isnull().any():
        print("Handling missing values in target...")
        y = y.fillna(y.mean())
    
    # Apply log transform if requested (useful for multiplicative relationships)
    if log_target:
        y = np.log1p(y)  # log1p avoids log(0) issues
        print("Target variable transformed with log1p.")
    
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
    
    model = LinearRegression()
    model.fit(X_train, y_train)
    
    y_pred_train = model.predict(X_train)
    y_pred_test = model.predict(X_test)
    
    # Metrics (if log target was used, transform back for interpretable errors)
    if y.name == 'weightedComplexity' and np.min(y) >= 0 and np.max(y) > 1e6:
        # If y is log transformed, compute errors on original scale
        y_train_orig = np.expm1(y_train)
        y_test_orig = np.expm1(y_test)
        y_pred_train_orig = np.expm1(y_pred_train)
        y_pred_test_orig = np.expm1(y_pred_test)
        
        train_mse = mean_squared_error(y_train_orig, y_pred_train_orig)
        test_mse = mean_squared_error(y_test_orig, y_pred_test_orig)
        train_mae = mean_absolute_error(y_train_orig, y_pred_train_orig)
        test_mae = mean_absolute_error(y_test_orig, y_pred_test_orig)
    else:
        train_mse = mean_squared_error(y_train, y_pred_train)
        test_mse = mean_squared_error(y_test, y_pred_test)
        train_mae = mean_absolute_error(y_train, y_pred_train)
        test_mae = mean_absolute_error(y_test, y_pred_test)
    
    train_r2 = r2_score(y_train, y_pred_train)
    test_r2 = r2_score(y_test, y_pred_test)
    
    print("\n=== Model Performance ===")
    print(f"Training MSE: {train_mse:.2f}")
    print(f"Testing  MSE: {test_mse:.2f}")
    print(f"Training MAE: {train_mae:.2f}")
    print(f"Testing  MAE: {test_mae:.2f}")
    print(f"Training R² Score: {train_r2:.4f}")
    print(f"Testing  R² Score: {test_r2:.4f}")
    
    print("\n=== Model Coefficients ===")
    coef_df = pd.DataFrame({
        'Feature': X.columns if not scale_features else [f'Feature_{i}' for i in range(X.shape[1])],
        'Coefficient': model.coef_
    })
    print(coef_df.to_string(index=False))
    print(f"\nIntercept: {model.intercept_:.4f}")
    
    return model, scaler, test_r2

def save_model(model, scaler, filepath='linear_regression_model.pkl'):
    model_data = {
        'model': model,
        'scaler': scaler,
        'model_type': 'LinearRegression'
    }
    joblib.dump(model_data, filepath)
    print(f"\nModel saved to {filepath}")

def load_model(filepath='linear_regression_model.pkl'):
    model_data = joblib.load(filepath)
    return model_data['model'], model_data['scaler']

if __name__ == "__main__":
    
    # ========= CONFIGURATION =========
    CSV_FILE_PATH = '../complexity/complexities.csv'
    TARGET_COLUMN = 'weightedComplexity'
    COLUMNS_TO_DROP = [
        'requestType', 'size', 'F', 'K', 'seedMode', 'stopOnExtinction',
        'minLength', 'seq1Length', 'seq2Length', 'stopOnFirst',
        'nmethods', 'nblocks', 'ninsts'
    ]
    
    # Feature engineering flags
    USE_LOG_TARGET = True          # recommended for multiplicative relationships
    ADD_POLYNOMIAL_FEATURES = False  # set True only if needed (may overfit)
    POLYNOMIAL_DEGREE = 2
    SCALE_FEATURES = False         # linear regression coefficients are interpretable without scaling
    
    try:
        # Load data
        X_raw, y, df = load_and_prepare_data(
            CSV_FILE_PATH, TARGET_COLUMN, COLUMNS_TO_DROP,
            log_target=USE_LOG_TARGET
        )
        
        # Add interaction features
        X_eng = engineer_features(
            X_raw,
            add_polynomial=ADD_POLYNOMIAL_FEATURES,
            degree=POLYNOMIAL_DEGREE
        )
        
        print(f"\nEngineered features shape: {X_eng.shape}")
        print(f"Engineered columns: {X_eng.columns.tolist()}")
        print("\nFirst few rows of engineered features:")
        print(X_eng.head())
        
        # Split and train
        model, scaler, score = train_linear_regression(
            X_eng, y,
            test_size=0.2,
            random_state=42,
            scale_features=SCALE_FEATURES
        )
        
        # Save model
        save_model(model, scaler, 'linear_regression_model.pkl')
        
    except FileNotFoundError:
        print(f"Error: File '{CSV_FILE_PATH}' not found. Please check the path.")
    except KeyError as e:
        print(f"Error: Column {e} not found in the CSV file.")
    except Exception as e:
        print(f"Error: {str(e)}")